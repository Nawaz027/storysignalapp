package com.storysignal.generation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storysignal.ai.entity.AIAnalysis;
import com.storysignal.ai.repository.AIAnalysisRepository;
import com.storysignal.ai.service.AiClient;
import com.storysignal.ai.service.AnthropicProperties;
import com.storysignal.article.entity.Article;
import com.storysignal.article.repository.ArticleRepository;
import com.storysignal.generation.dto.BatchGenerateItem;
import com.storysignal.generation.dto.ReelFormat;
import com.storysignal.generation.dto.ReelResponse;
import com.storysignal.generation.entity.ReelPackage;
import com.storysignal.generation.prompt.ReelPromptBuilder;
import com.storysignal.generation.repository.ReelPackageRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReelGenerationServiceTest {

    private ArticleRepository articleRepository;
    private AIAnalysisRepository analysisRepository;
    private ReelPackageRepository reelPackageRepository;
    private AiClient aiClient;
    private ReelGenerationService service;

    private final UUID articleId = UUID.randomUUID();
    private Article article;

    @BeforeEach
    void setUp() {
        articleRepository = mock(ArticleRepository.class);
        analysisRepository = mock(AIAnalysisRepository.class);
        reelPackageRepository = mock(ReelPackageRepository.class);
        aiClient = mock(AiClient.class);
        AnthropicProperties properties = new AnthropicProperties("test-key", 4096,
                new AnthropicProperties.Model("claude-haiku-4-5-20251001", "claude-sonnet-5"));
        ReelDisclosureProperties disclosureProperties = new ReelDisclosureProperties(true, "Script assisted by AI.");

        service = new ReelGenerationService(articleRepository, analysisRepository, reelPackageRepository,
                aiClient, new ReelPromptBuilder(), properties, new ObjectMapper(), disclosureProperties);

        article = new Article("Title", "content", "summary", "TechCrunch",
                "https://example.com/a", null, Instant.now());
        when(articleRepository.findById(articleId)).thenReturn(Optional.of(article));
        when(analysisRepository.findFirstByArticleIdAndStatusOrderByCreatedAtDesc(articleId, AIAnalysis.STATUS_SUCCESS))
                .thenReturn(Optional.empty());
    }

    @Test
    void storesSuccessfulReelPackageWithThreeHooks() {
        when(reelPackageRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId)).thenReturn(Optional.empty());
        when(aiClient.complete(anyString(), anyString())).thenReturn("""
                {"hooks":["h1","h2","h3"],"script":"s","caption":"c","thumbnail":"t","cta":"call","broll":["a","b"]}
                """);

        ReelResponse response = service.generate(articleId, false, null, ReelFormat.NEWS_EXPLAINER);

        assertThat(response.status()).isEqualTo(ReelPackage.STATUS_SUCCESS);
        assertThat(response.hooks()).contains("h1", "h2", "h3");
        assertThat(response.broll()).contains("a", "b");
        assertThat(response.format()).isEqualTo("NEWS_EXPLAINER");
        assertThat(response.disclosureNote()).isEqualTo("Script assisted by AI.");
    }

    @Test
    void omitsDisclosureNoteWhenDisabled() {
        ReelDisclosureProperties disabled = new ReelDisclosureProperties(false, "Script assisted by AI.");
        service = new ReelGenerationService(articleRepository, analysisRepository, reelPackageRepository,
                aiClient, new ReelPromptBuilder(), new AnthropicProperties("k", 4096, new AnthropicProperties.Model("m", "m")),
                new ObjectMapper(), disabled);
        when(reelPackageRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId)).thenReturn(Optional.empty());
        when(aiClient.complete(anyString(), anyString())).thenReturn("""
                {"hooks":["h1","h2","h3"],"script":"s","caption":"c","thumbnail":"t","cta":"call","broll":[]}
                """);

        ReelResponse response = service.generate(articleId, false, null, ReelFormat.NEWS_EXPLAINER);

        assertThat(response.disclosureNote()).isNull();
    }

    @Test
    void storesFailureWhenAnthropicThrows() {
        when(reelPackageRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId)).thenReturn(Optional.empty());
        when(aiClient.complete(anyString(), anyString())).thenThrow(new RuntimeException("boom"));

        ReelResponse response = service.generate(articleId, false, null, ReelFormat.NEWS_EXPLAINER);

        assertThat(response.status()).isEqualTo(ReelPackage.STATUS_FAILED);
        assertThat(response.errorMessage()).isEqualTo("boom");
    }

    @Test
    void reusesExistingReelPackageWhenNotRegenerating() {
        ReelPackage existing = ReelPackage.success(article, "[\"h1\",\"h2\",\"h3\"]", "s", "c", "t", "cta", "[]",
                ReelFormat.NEWS_EXPLAINER.name());
        when(reelPackageRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId)).thenReturn(Optional.of(existing));

        ReelResponse response = service.generate(articleId, false, null, ReelFormat.NEWS_EXPLAINER);

        assertThat(response.hooks()).contains("h1");
        verifyNoInteractions(aiClient);
    }

    @Test
    void usesPastedFullContentOverRssExcerptWhenProvided() {
        when(reelPackageRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId)).thenReturn(Optional.empty());
        when(aiClient.complete(anyString(), anyString())).thenReturn("""
                {"hooks":["h1","h2","h3"],"script":"s","caption":"c","thumbnail":"t","cta":"call","broll":[]}
                """);

        service.generate(articleId, false, "the real full article text, not the RSS excerpt", ReelFormat.NEWS_EXPLAINER);

        verify(aiClient).complete(eq("claude-sonnet-5"),
                org.mockito.ArgumentMatchers.contains("the real full article text, not the RSS excerpt"));
    }

    @Test
    void hotTakeFormatChangesThePromptInstruction() {
        when(reelPackageRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId)).thenReturn(Optional.empty());
        when(aiClient.complete(anyString(), anyString())).thenReturn("""
                {"hooks":["h1","h2","h3"],"script":"s","caption":"c","thumbnail":"t","cta":"call","broll":[]}
                """);

        service.generate(articleId, false, null, ReelFormat.HOT_TAKE);

        verify(aiClient).complete(anyString(), org.mockito.ArgumentMatchers.contains("hot take"));
    }

    @Test
    void batchGenerateSkipsUnknownArticleAndContinues() {
        UUID unknownId = UUID.randomUUID();
        when(articleRepository.findById(unknownId)).thenReturn(Optional.empty());
        when(reelPackageRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId)).thenReturn(Optional.empty());
        when(aiClient.complete(anyString(), anyString())).thenReturn("""
                {"hooks":["h1","h2","h3"],"script":"s","caption":"c","thumbnail":"t","cta":"call","broll":[]}
                """);

        List<ReelResponse> responses = service.batchGenerate(
                List.of(new BatchGenerateItem(unknownId, null), new BatchGenerateItem(articleId, null)),
                false, ReelFormat.NEWS_EXPLAINER);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).status()).isEqualTo(ReelPackage.STATUS_SUCCESS);
    }
}
