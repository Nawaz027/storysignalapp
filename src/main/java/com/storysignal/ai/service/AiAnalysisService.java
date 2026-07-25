package com.storysignal.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storysignal.ai.dto.AnalysisResponse;
import com.storysignal.ai.dto.AnalysisResult;
import com.storysignal.ai.dto.AnalyzePendingResponse;
import com.storysignal.ai.entity.AIAnalysis;
import com.storysignal.ai.prompt.AnalysisPromptBuilder;
import com.storysignal.ai.repository.AIAnalysisRepository;
import com.storysignal.analytics.AnalyticsRepository;
import com.storysignal.analytics.TopPerformingProjection;
import com.storysignal.article.entity.Article;
import com.storysignal.article.repository.ArticleRepository;
import com.storysignal.article.service.ArticleMetadataFetcher;
import com.storysignal.common.exception.ResourceNotFoundException;
import com.storysignal.common.util.JsonTextUtils;
import com.storysignal.connector.rss.RssConnectorProperties;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Editorial evaluation of articles: is this worth a reel, and why. By default an article is never
 * analysed more than once — a call on an already-successfully-analysed article just returns the
 * stored result. A prior failure doesn't block a retry. Passing {@code regenerate=true} bypasses
 * that short-circuit (e.g. after switching AI providers/models and wanting a second opinion).
 */
@Service
public class AiAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(AiAnalysisService.class);

    /** Below this many past scored+performed reels, calibration examples are noise, not signal. */
    private static final int MIN_HISTORICAL_EXAMPLES = 3;

    /** opportunityScore is 0-100; treat 50+ as "the AI was confident this was worth covering". */
    private static final int SCORE_MIDPOINT = 50;

    private final ArticleRepository articleRepository;
    private final AIAnalysisRepository analysisRepository;
    private final AiClient aiClient;
    private final AnalysisPromptBuilder promptBuilder;
    private final AiModelProperties modelProperties;
    private final ObjectMapper objectMapper;
    private final ArticleMetadataFetcher metadataFetcher;
    private final CoverageSignalService coverageSignalService;
    private final RssConnectorProperties rssConnectorProperties;
    private final AnalyticsRepository analyticsRepository;

    public AiAnalysisService(ArticleRepository articleRepository, AIAnalysisRepository analysisRepository,
                              AiClient aiClient, AnalysisPromptBuilder promptBuilder,
                              AiModelProperties modelProperties, ObjectMapper objectMapper,
                              ArticleMetadataFetcher metadataFetcher, CoverageSignalService coverageSignalService,
                              RssConnectorProperties rssConnectorProperties, AnalyticsRepository analyticsRepository) {
        this.articleRepository = articleRepository;
        this.analysisRepository = analysisRepository;
        this.aiClient = aiClient;
        this.promptBuilder = promptBuilder;
        this.modelProperties = modelProperties;
        this.objectMapper = objectMapper;
        this.metadataFetcher = metadataFetcher;
        this.coverageSignalService = coverageSignalService;
        this.rssConnectorProperties = rssConnectorProperties;
        this.analyticsRepository = analyticsRepository;
    }

    public AnalysisResponse analyze(UUID articleId) {
        return analyze(articleId, false);
    }

    public AnalysisResponse analyze(UUID articleId, boolean regenerate) {
        Article article = articleRepository.findById(articleId)
                .orElseThrow(() -> new ResourceNotFoundException("Article not found: " + articleId));

        if (!regenerate) {
            var existing = analysisRepository.findFirstByArticleIdAndStatusOrderByCreatedAtDesc(
                    articleId, AIAnalysis.STATUS_SUCCESS);
            if (existing.isPresent()) {
                return AnalysisResponse.from(existing.get());
            }
        }

        AIAnalysis analysis;
        long startedAt = System.currentTimeMillis();
        try {
            String enrichedDescription = metadataFetcher.fetchOgDescription(article.getUrl()).orElse(null);
            Instant cutoff = Instant.now().minus(rssConnectorProperties.maxAgeHours(), ChronoUnit.HOURS);
            List<Article> recentArticles = articleRepository.findAllByPublishedAtAfter(cutoff);
            List<String> otherSourcesCovering =
                    coverageSignalService.findOtherSourcesCoveringSameStory(article, recentArticles);
            List<String> historicalTopPerformers = buildHistoricalContext();
            String prompt = promptBuilder.build(article, enrichedDescription, otherSourcesCovering,
                    historicalTopPerformers);
            String raw = aiClient.complete(modelProperties.analysisModel(), prompt);
            AnalysisResult result = objectMapper.readValue(JsonTextUtils.stripMarkdownFences(raw), AnalysisResult.class);
            String bestAudienceJson = objectMapper.writeValueAsString(
                    result.bestAudience() != null ? result.bestAudience() : List.of());
            analysis = AIAnalysis.success(article, result.shouldCover(), result.opportunityScore(),
                    result.whyPeopleCare(), bestAudienceJson, result.emotion(), result.urgency(),
                    result.shelfLife(), result.bestHook());

            article.setStatus(Article.STATUS_ANALYZED);
            articleRepository.save(article);

            log.info("AI analysis succeeded: articleId={} latencyMs={}", articleId,
                    System.currentTimeMillis() - startedAt);
        } catch (Exception e) {
            log.error("AI analysis failed: articleId={} latencyMs={}", articleId,
                    System.currentTimeMillis() - startedAt, e);
            analysis = AIAnalysis.failed(article, e.getMessage());
        }

        analysisRepository.save(analysis);
        return AnalysisResponse.from(analysis);
    }

    /**
     * A small, honest feedback loop: past reels with real recorded performance feed back into
     * future scoring as few-shot context — not auto-tuning, just giving the model a chance to
     * notice patterns. Deliberately surfaces *misses* (where the score was wrong), not just
     * wins — showing only winners would bias the model toward "more of what already got views"
     * rather than actually correcting its own overconfidence/underconfidence. "Performed well"
     * is relative to this channel's own median views, not a fixed number, so it stays meaningful
     * as the account grows. Returns empty until there's enough logged history to be signal, not
     * noise.
     */
    private List<String> buildHistoricalContext() {
        List<TopPerformingProjection> scored = analyticsRepository.findTopPerforming().stream()
                .filter(p -> p.getOpportunityScore() != null && p.getViews() != null)
                .toList();
        if (scored.size() < MIN_HISTORICAL_EXAMPLES) {
            return List.of();
        }

        double medianViews = median(scored.stream().mapToInt(TopPerformingProjection::getViews).toArray());
        List<String> examples = new ArrayList<>();

        scored.stream()
                .filter(p -> p.getOpportunityScore() >= SCORE_MIDPOINT && p.getViews() < medianViews)
                .findFirst()
                .ifPresent(p -> examples.add(
                        ("MISS (overconfident) — \"%s\" got a high score (%d) but underperformed (%d views, "
                                + "below this channel's median).")
                                .formatted(p.getArticleTitle(), p.getOpportunityScore(), p.getViews())));

        scored.stream()
                .filter(p -> p.getOpportunityScore() < SCORE_MIDPOINT && p.getViews() >= medianViews)
                .findFirst()
                .ifPresent(p -> examples.add(
                        ("MISS (underconfident) — \"%s\" got a low score (%d) but actually performed well "
                                + "(%d views, at/above this channel's median). Don't undervalue stories like this.")
                                .formatted(p.getArticleTitle(), p.getOpportunityScore(), p.getViews())));

        scored.stream()
                .filter(p -> p.getOpportunityScore() >= SCORE_MIDPOINT && p.getViews() >= medianViews)
                .max(Comparator.comparingInt(TopPerformingProjection::getViews))
                .ifPresent(p -> examples.add(
                        ("HIT (confirmed) — \"%s\" got a high score (%d) and performed well (%d views), "
                                + "validating that call.")
                                .formatted(p.getArticleTitle(), p.getOpportunityScore(), p.getViews())));

        return examples;
    }

    private static double median(int[] values) {
        int[] sorted = values.clone();
        Arrays.sort(sorted);
        int n = sorted.length;
        return n % 2 == 0 ? (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0 : sorted[n / 2];
    }

    public AnalysisResponse getAnalysis(UUID articleId) {
        return analysisRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId)
                .map(AnalysisResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("No analysis found for article: " + articleId));
    }

    public record BulkAnalysisResult(int analyzed, int shouldCoverCount) {
    }

    /**
     * Analyzes each article in turn; one bad item (unexpected exception, not just an LLM/parse
     * failure — {@link #analyze} already turns those into a stored {@code FAILED} result rather
     * than throwing) is logged and skipped, the rest still run.
     */
    public BulkAnalysisResult analyzeAll(List<UUID> articleIds, boolean regenerate) {
        int analyzed = 0;
        int shouldCoverCount = 0;
        for (UUID articleId : articleIds) {
            try {
                AnalysisResponse response = analyze(articleId, regenerate);
                analyzed++;
                if (Boolean.TRUE.equals(response.shouldCover())) {
                    shouldCoverCount++;
                }
            } catch (Exception e) {
                log.error("Bulk analyze failed for article, continuing: articleId={}", articleId, e);
            }
        }
        return new BulkAnalysisResult(analyzed, shouldCoverCount);
    }

    /**
     * Catch-up/redo action over articles already in the DB, scoped to the same freshness window
     * used for ingest. {@code regenerate=false} (the backlog catch-up case) only touches articles
     * never successfully analyzed; {@code regenerate=true} (the "I switched models, redo recent
     * analysis" case) re-analyzes every in-window article regardless of prior status.
     */
    public AnalyzePendingResponse analyzePending(boolean regenerate) {
        Instant cutoff = Instant.now().minus(rssConnectorProperties.maxAgeHours(), ChronoUnit.HOURS);
        List<UUID> candidateIds = (regenerate
                ? articleRepository.findAllByPublishedAtAfter(cutoff)
                : articleRepository.findAllByStatusAndPublishedAtAfter(Article.STATUS_PENDING, cutoff))
                .stream().map(Article::getId).toList();
        BulkAnalysisResult result = analyzeAll(candidateIds, regenerate);
        return new AnalyzePendingResponse(candidateIds.size(), result.analyzed(), result.shouldCoverCount());
    }
}
