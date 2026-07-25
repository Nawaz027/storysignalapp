package com.storysignal.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storysignal.ai.dto.AnalysisResponse;
import com.storysignal.ai.entity.AIAnalysis;
import com.storysignal.ai.prompt.AnalysisPromptBuilder;
import com.storysignal.ai.repository.AIAnalysisRepository;
import com.storysignal.analytics.AnalyticsRepository;
import com.storysignal.analytics.TopPerformingProjection;
import com.storysignal.article.entity.Article;
import com.storysignal.article.repository.ArticleRepository;
import com.storysignal.article.service.ArticleMetadataFetcher;
import com.storysignal.connector.rss.RssConnectorProperties;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class AiAnalysisServiceTest {

    private ArticleRepository articleRepository;
    private AIAnalysisRepository analysisRepository;
    private AiClient aiClient;
    private ArticleMetadataFetcher metadataFetcher;
    private AnalyticsRepository analyticsRepository;
    private AiAnalysisService service;

    private final UUID articleId = UUID.randomUUID();
    private Article article;

    @BeforeEach
    void setUp() {
        articleRepository = mock(ArticleRepository.class);
        analysisRepository = mock(AIAnalysisRepository.class);
        aiClient = mock(AiClient.class);
        metadataFetcher = mock(ArticleMetadataFetcher.class);
        analyticsRepository = mock(AnalyticsRepository.class);
        when(metadataFetcher.fetchOgDescription(org.mockito.ArgumentMatchers.anyString())).thenReturn(Optional.empty());
        when(articleRepository.findAllByPublishedAtAfter(org.mockito.ArgumentMatchers.any())).thenReturn(List.of());
        when(analyticsRepository.findTopPerforming()).thenReturn(List.of());
        AnalysisPromptBuilder promptBuilder = new AnalysisPromptBuilder();
        AnthropicProperties properties = new AnthropicProperties("test-key", 4096,
                new AnthropicProperties.Model("claude-haiku-4-5-20251001", "claude-sonnet-5"));
        RssConnectorProperties rssConnectorProperties = new RssConnectorProperties(List.of(), 72);

        service = new AiAnalysisService(articleRepository, analysisRepository, aiClient, promptBuilder,
                properties, new ObjectMapper(), metadataFetcher, new CoverageSignalService(), rssConnectorProperties,
                analyticsRepository);

        article = new Article("Title", "content", "summary", "TechCrunch",
                "https://example.com/a", null, Instant.now());
        when(articleRepository.findById(articleId)).thenReturn(Optional.of(article));
    }

    @Test
    void storesSuccessfulAnalysisAndMarksArticleAnalyzed() {
        when(analysisRepository.findFirstByArticleIdAndStatusOrderByCreatedAtDesc(articleId, AIAnalysis.STATUS_SUCCESS))
                .thenReturn(Optional.empty());
        when(aiClient.complete(anyString(), anyString())).thenReturn("""
                {"shouldCover":true,"opportunityScore":80,"whyPeopleCare":"because",\
                "bestAudience":["tech enthusiasts"],"emotion":"excitement","urgency":"high",\
                "shelfLife":"1 day","bestHook":"You won't believe this"}
                """);

        AnalysisResponse response = service.analyze(articleId);

        assertThat(response.shouldCover()).isTrue();
        assertThat(response.opportunityScore()).isEqualTo(80);
        assertThat(response.status()).isEqualTo(AIAnalysis.STATUS_SUCCESS);
        assertThat(article.getStatus()).isEqualTo(Article.STATUS_ANALYZED);

        ArgumentCaptor<AIAnalysis> captor = ArgumentCaptor.forClass(AIAnalysis.class);
        verify(analysisRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(AIAnalysis.STATUS_SUCCESS);
    }

    @Test
    void promptPrioritizesAiAndFuturisticTechOverRoutinePhoneContent() {
        when(analysisRepository.findFirstByArticleIdAndStatusOrderByCreatedAtDesc(articleId, AIAnalysis.STATUS_SUCCESS))
                .thenReturn(Optional.empty());
        when(aiClient.complete(anyString(), anyString())).thenReturn("""
                {"shouldCover":true,"opportunityScore":80,"whyPeopleCare":"because",\
                "bestAudience":["tech enthusiasts"],"emotion":"excitement","urgency":"high",\
                "shelfLife":"1 day","bestHook":"You won't believe this"}
                """);

        service.analyze(articleId);

        ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
        verify(aiClient).complete(anyString(), promptCaptor.capture());
        assertThat(promptCaptor.getValue())
                .contains("AI and agentic AI", "robotics", "futuristic technology")
                .contains("Score", "DOWN", "routine phone pricing", "spec-sheet comparisons");
    }

    @Test
    void storesFailureWhenAnthropicThrowsAndLeavesArticlePending() {
        when(analysisRepository.findFirstByArticleIdAndStatusOrderByCreatedAtDesc(articleId, AIAnalysis.STATUS_SUCCESS))
                .thenReturn(Optional.empty());
        when(aiClient.complete(anyString(), anyString())).thenThrow(new RuntimeException("boom"));

        AnalysisResponse response = service.analyze(articleId);

        assertThat(response.status()).isEqualTo(AIAnalysis.STATUS_FAILED);
        assertThat(response.errorMessage()).isEqualTo("boom");
        assertThat(article.getStatus()).isEqualTo(Article.STATUS_PENDING);
    }

    @Test
    void neverReAnalyzesAnAlreadySuccessfulArticle() {
        AIAnalysis existing = AIAnalysis.success(article, true, 50, "why", "[\"aud\"]", "emo", "low", "1 week", "hook");
        when(analysisRepository.findFirstByArticleIdAndStatusOrderByCreatedAtDesc(articleId, AIAnalysis.STATUS_SUCCESS))
                .thenReturn(Optional.of(existing));

        AnalysisResponse response = service.analyze(articleId);

        assertThat(response.opportunityScore()).isEqualTo(50);
        verifyNoInteractions(aiClient);
    }

    @Test
    void usesEnrichedOgDescriptionOverRssSummaryWhenAvailable() {
        when(analysisRepository.findFirstByArticleIdAndStatusOrderByCreatedAtDesc(articleId, AIAnalysis.STATUS_SUCCESS))
                .thenReturn(Optional.empty());
        when(metadataFetcher.fetchOgDescription("https://example.com/a"))
                .thenReturn(Optional.of("a much punchier og:description straight from the article page"));
        when(aiClient.complete(anyString(), anyString())).thenReturn("""
                {"shouldCover":true,"opportunityScore":80,"whyPeopleCare":"because",\
                "bestAudience":["tech enthusiasts"],"emotion":"excitement","urgency":"high",\
                "shelfLife":"1 day","bestHook":"You won't believe this"}
                """);

        service.analyze(articleId);

        verify(aiClient).complete(anyString(),
                org.mockito.ArgumentMatchers.contains("a much punchier og:description straight from the article page"));
    }

    @Test
    void passesCrossSourceCoverageSignalIntoThePrompt() {
        article.setTitle("Apple announces new iPhone with USB-C charging");
        when(analysisRepository.findFirstByArticleIdAndStatusOrderByCreatedAtDesc(articleId, AIAnalysis.STATUS_SUCCESS))
                .thenReturn(Optional.empty());
        Article otherSourceSameStory = new Article("Apple announces new iPhone with USB-C charging today",
                "content", "summary", "The Verge", "https://example.com/other", null, Instant.now());
        when(articleRepository.findAllByPublishedAtAfter(org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(otherSourceSameStory));
        when(aiClient.complete(anyString(), anyString())).thenReturn("""
                {"shouldCover":true,"opportunityScore":80,"whyPeopleCare":"because",\
                "bestAudience":["tech enthusiasts"],"emotion":"excitement","urgency":"high",\
                "shelfLife":"1 day","bestHook":"You won't believe this"}
                """);

        service.analyze(articleId);

        verify(aiClient).complete(anyString(), org.mockito.ArgumentMatchers.contains("The Verge"));
    }

    @Test
    void feedsConfirmedHitIntoThePromptWhenAllHistoryAgrees() {
        when(analysisRepository.findFirstByArticleIdAndStatusOrderByCreatedAtDesc(articleId, AIAnalysis.STATUS_SUCCESS))
                .thenReturn(Optional.empty());
        List<TopPerformingProjection> topPerformers = List.of(
                topPerformer("A viral iPhone leak story", 80, 50000),
                topPerformer("A surprising Android update", 75, 50000),
                topPerformer("A Pixel pricing scandal", 90, 50000));
        when(analyticsRepository.findTopPerforming()).thenReturn(topPerformers);
        when(aiClient.complete(anyString(), anyString())).thenReturn("""
                {"shouldCover":true,"opportunityScore":80,"whyPeopleCare":"because",\
                "bestAudience":["tech enthusiasts"],"emotion":"excitement","urgency":"high",\
                "shelfLife":"1 day","bestHook":"You won't believe this"}
                """);

        service.analyze(articleId);

        verify(aiClient).complete(anyString(), org.mockito.ArgumentMatchers.contains("HIT (confirmed)"));
    }

    @Test
    void surfacesOverconfidentAndUnderconfidentMissesNotJustWinners() {
        when(analysisRepository.findFirstByArticleIdAndStatusOrderByCreatedAtDesc(articleId, AIAnalysis.STATUS_SUCCESS))
                .thenReturn(Optional.empty());
        // High score but flopped (overconfident), low score but actually did great (underconfident),
        // plus one confirmed hit for balance.
        List<TopPerformingProjection> history = List.of(
                topPerformer("Predicted big, but flopped", 85, 1000),
                topPerformer("Dismissed, but went big", 20, 90000),
                topPerformer("Predicted big, went big", 80, 60000));
        when(analyticsRepository.findTopPerforming()).thenReturn(history);
        when(aiClient.complete(anyString(), anyString())).thenReturn("""
                {"shouldCover":true,"opportunityScore":80,"whyPeopleCare":"because",\
                "bestAudience":["tech enthusiasts"],"emotion":"excitement","urgency":"high",\
                "shelfLife":"1 day","bestHook":"You won't believe this"}
                """);

        service.analyze(articleId);

        ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
        verify(aiClient).complete(anyString(), promptCaptor.capture());
        String prompt = promptCaptor.getValue();
        assertThat(prompt).contains("MISS (overconfident)", "Predicted big, but flopped",
                "MISS (underconfident)", "Dismissed, but went big",
                "HIT (confirmed)", "Predicted big, went big");
    }

    @Test
    void omitsHistoricalContextWhenNotEnoughDataYet() {
        when(analysisRepository.findFirstByArticleIdAndStatusOrderByCreatedAtDesc(articleId, AIAnalysis.STATUS_SUCCESS))
                .thenReturn(Optional.empty());
        List<TopPerformingProjection> onlyOne = List.of(topPerformer("Only one example", 80, 50000));
        when(analyticsRepository.findTopPerforming()).thenReturn(onlyOne);
        when(aiClient.complete(anyString(), anyString())).thenReturn("""
                {"shouldCover":true,"opportunityScore":80,"whyPeopleCare":"because",\
                "bestAudience":["tech enthusiasts"],"emotion":"excitement","urgency":"high",\
                "shelfLife":"1 day","bestHook":"You won't believe this"}
                """);

        service.analyze(articleId);

        verify(aiClient).complete(anyString(),
                org.mockito.ArgumentMatchers.contains("Not enough logged performance history"));
    }

    private static TopPerformingProjection topPerformer(String title, int opportunityScore, int views) {
        TopPerformingProjection projection = mock(TopPerformingProjection.class);
        when(projection.getArticleTitle()).thenReturn(title);
        when(projection.getOpportunityScore()).thenReturn(opportunityScore);
        when(projection.getViews()).thenReturn(views);
        return projection;
    }

    @Test
    void getAnalysisReturnsLatestAttemptRegardlessOfStatus() {
        AIAnalysis failed = AIAnalysis.failed(article, "boom");
        when(analysisRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId)).thenReturn(Optional.of(failed));

        AnalysisResponse response = service.getAnalysis(articleId);

        assertThat(response.status()).isEqualTo(AIAnalysis.STATUS_FAILED);
    }

    @Test
    void regenerateTrueBypassesTheNeverReAnalyzeShortCircuit() {
        AIAnalysis existing = AIAnalysis.success(article, true, 50, "why", "[\"aud\"]", "emo", "low", "1 week", "hook");
        when(analysisRepository.findFirstByArticleIdAndStatusOrderByCreatedAtDesc(articleId, AIAnalysis.STATUS_SUCCESS))
                .thenReturn(Optional.of(existing));
        when(aiClient.complete(anyString(), anyString())).thenReturn("""
                {"shouldCover":true,"opportunityScore":95,"whyPeopleCare":"because",\
                "bestAudience":["tech enthusiasts"],"emotion":"excitement","urgency":"high",\
                "shelfLife":"1 day","bestHook":"A brand new hook"}
                """);

        AnalysisResponse response = service.analyze(articleId, true);

        assertThat(response.opportunityScore()).isEqualTo(95);
        verify(aiClient).complete(anyString(), anyString());
    }

    @Test
    void analyzeAllCountsSuccessesAndShouldCoverThenContinuesPastAFailure() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        Article firstArticle = new Article("First", "c", "s", "Src", "https://example.com/1", null, Instant.now());
        when(articleRepository.findById(first)).thenReturn(Optional.of(firstArticle));
        when(articleRepository.findById(second)).thenReturn(Optional.empty());
        when(analysisRepository.findFirstByArticleIdAndStatusOrderByCreatedAtDesc(first, AIAnalysis.STATUS_SUCCESS))
                .thenReturn(Optional.empty());
        when(aiClient.complete(anyString(), anyString())).thenReturn("""
                {"shouldCover":true,"opportunityScore":80,"whyPeopleCare":"because",\
                "bestAudience":["tech enthusiasts"],"emotion":"excitement","urgency":"high",\
                "shelfLife":"1 day","bestHook":"You won't believe this"}
                """);

        AiAnalysisService.BulkAnalysisResult result = service.analyzeAll(List.of(first, second), false);

        assertThat(result.analyzed()).isEqualTo(1);
        assertThat(result.shouldCoverCount()).isEqualTo(1);
    }

    @Test
    void analyzePendingDefaultOnlyQueriesPendingArticlesInWindow() {
        when(articleRepository.findAllByStatusAndPublishedAtAfter(org.mockito.ArgumentMatchers.eq(Article.STATUS_PENDING),
                org.mockito.ArgumentMatchers.any())).thenReturn(List.of());

        var response = service.analyzePending(false);

        assertThat(response.candidateCount()).isZero();
        verify(articleRepository).findAllByStatusAndPublishedAtAfter(org.mockito.ArgumentMatchers.eq(Article.STATUS_PENDING),
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void analyzePendingRegenerateQueriesEveryInWindowArticleRegardlessOfStatus() {
        when(articleRepository.findAllByPublishedAtAfter(org.mockito.ArgumentMatchers.any())).thenReturn(List.of());

        var response = service.analyzePending(true);

        assertThat(response.candidateCount()).isZero();
        verify(articleRepository).findAllByPublishedAtAfter(org.mockito.ArgumentMatchers.any());
    }
}
