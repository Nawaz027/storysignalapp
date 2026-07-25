package com.storysignal.article.service;

import com.storysignal.ai.service.AiAnalysisService;
import com.storysignal.article.dto.ArticleDTO;
import com.storysignal.article.dto.RefreshResponse;
import com.storysignal.article.entity.Article;
import com.storysignal.article.repository.ArticleRepository;
import com.storysignal.connector.rss.ConnectorHealthService;
import com.storysignal.connector.rss.RssConnectorProperties;
import com.storysignal.connector.rss.SourceConnector;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Runs every configured {@link SourceConnector}, persisting new articles and skipping duplicates
 * by URL. A single connector failing (bad feed, network error, etc.) never stops the others.
 * Articles older than {@code connectors.rss.max-age-hours} are ignored — only the latest news
 * gets posted, and some feeds (e.g. a blog that posts rarely) serve their entire history anyway.
 *
 * <p>When {@code analyze=true}, every newly-ingested article is also analyzed as part of the same
 * call, so {@code refresh} can be the one action that takes you from "nothing" to "today's
 * suggestions" — no separate per-article step. Pass {@code analyze=false} to just ingest (e.g.
 * when you want to read new articles yourself before deciding anything's worth an LLM call).
 * Either way this is still manually triggered, not a background scheduler.
 */
@Service
public class ArticleRefreshService {

    private static final Logger log = LoggerFactory.getLogger(ArticleRefreshService.class);

    private final List<SourceConnector> connectors;
    private final ArticleRepository articleRepository;
    private final RssConnectorProperties connectorProperties;
    private final AiAnalysisService aiAnalysisService;
    private final ConnectorHealthService connectorHealthService;

    public ArticleRefreshService(List<SourceConnector> connectors, ArticleRepository articleRepository,
                                  RssConnectorProperties connectorProperties, AiAnalysisService aiAnalysisService,
                                  ConnectorHealthService connectorHealthService) {
        this.connectors = connectors;
        this.articleRepository = articleRepository;
        this.connectorProperties = connectorProperties;
        this.aiAnalysisService = aiAnalysisService;
        this.connectorHealthService = connectorHealthService;
    }

    public RefreshResponse refresh(boolean analyze) {
        Instant cutoff = Instant.now().minus(connectorProperties.maxAgeHours(), ChronoUnit.HOURS);
        int totalFetched = 0;
        int newArticles = 0;
        int duplicatesSkipped = 0;
        List<UUID> newlyIngestedArticleIds = new ArrayList<>();

        for (SourceConnector connector : connectors) {
            long startedAt = System.currentTimeMillis();
            List<ArticleDTO> fetched;
            try {
                fetched = connector.fetchLatest();
                connectorHealthService.recordSuccess(connector.getName(), fetched.size());
            } catch (Exception e) {
                log.error("RSS connector failed, continuing: source={}", connector.getName(), e);
                connectorHealthService.recordFailure(connector.getName(), e.getMessage());
                continue;
            }

            List<ArticleDTO> withinWindow = fetched.stream()
                    .filter(dto -> dto.publishedAt() == null || !dto.publishedAt().isBefore(cutoff))
                    .toList();
            int skippedForAge = fetched.size() - withinWindow.size();

            totalFetched += withinWindow.size();
            for (ArticleDTO dto : withinWindow) {
                if (dto.url() == null || dto.url().isBlank()) {
                    log.warn("Skipping article with no URL: source={} title={}", connector.getName(), dto.title());
                    continue;
                }
                if (articleRepository.findByUrl(dto.url()).isPresent()) {
                    duplicatesSkipped++;
                    continue;
                }
                Article article = new Article(dto.title(), dto.content(), dto.summary(), dto.source(), dto.url(),
                        dto.imageUrl(), dto.publishedAt());
                articleRepository.save(article);
                newArticles++;
                newlyIngestedArticleIds.add(article.getId());
            }

            log.info("RSS connector run complete: source={} fetched={} skippedForAge={} durationMs={}",
                    connector.getName(), fetched.size(), skippedForAge, System.currentTimeMillis() - startedAt);
        }

        if (!analyze) {
            return new RefreshResponse(totalFetched, newArticles, duplicatesSkipped, 0, 0);
        }

        AiAnalysisService.BulkAnalysisResult result = aiAnalysisService.analyzeAll(newlyIngestedArticleIds, false);
        return new RefreshResponse(totalFetched, newArticles, duplicatesSkipped, result.analyzed(),
                result.shouldCoverCount());
    }
}
