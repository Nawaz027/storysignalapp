package com.storysignal.generation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storysignal.ai.repository.AIAnalysisRepository;
import com.storysignal.ai.service.OpenAiClient;
import com.storysignal.ai.service.OpenAiProperties;
import com.storysignal.article.entity.Article;
import com.storysignal.article.repository.ArticleRepository;
import com.storysignal.generation.dto.ReelResponse;
import com.storysignal.generation.entity.ReelPackage;
import com.storysignal.generation.prompt.ReelPromptBuilder;
import com.storysignal.generation.repository.ReelPackageRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReelGenerationServiceTest {

    private ArticleRepository articleRepository;
    private AIAnalysisRepository analysisRepository;
    private ReelPackageRepository reelPackageRepository;
    private OpenAiClient openAiClient;
    private ReelGenerationService service;

    private final UUID articleId = UUID.randomUUID();
    private Article article;

    @BeforeEach
    void setUp() {
        articleRepository = mock(ArticleRepository.class);
        analysisRepository = mock(AIAnalysisRepository.class);
        reelPackageRepository = mock(ReelPackageRepository.class);
        openAiClient = mock(OpenAiClient.class);
        OpenAiProperties properties = new OpenAiProperties("test-key", new OpenAiProperties.Model("gpt-4.1-mini", "gpt-4.1-mini"));

        service = new ReelGenerationService(articleRepository, analysisRepository, reelPackageRepository,
                openAiClient, new ReelPromptBuilder(), properties, new ObjectMapper());

        article = new Article("Title", "content", "summary", "TechCrunch",
                "https://example.com/a", null, Instant.now());
        when(articleRepository.findById(articleId)).thenReturn(Optional.of(article));
        when(analysisRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId)).thenReturn(Optional.empty());
    }

    @Test
    void storesSuccessfulReelPackage() {
        when(reelPackageRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId)).thenReturn(Optional.empty());
        when(openAiClient.complete(anyString(), anyString())).thenReturn("""
                {"hook":"h","script":"s","caption":"c","thumbnail":"t","cta":"call","broll":["a","b"]}
                """);

        ReelResponse response = service.generate(articleId, false);

        assertThat(response.status()).isEqualTo(ReelPackage.STATUS_SUCCESS);
        assertThat(response.hook()).isEqualTo("h");
        assertThat(response.broll()).contains("a", "b");
    }

    @Test
    void storesFailureWhenOpenAiThrows() {
        when(reelPackageRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId)).thenReturn(Optional.empty());
        when(openAiClient.complete(anyString(), anyString())).thenThrow(new RuntimeException("boom"));

        ReelResponse response = service.generate(articleId, false);

        assertThat(response.status()).isEqualTo(ReelPackage.STATUS_FAILED);
        assertThat(response.errorMessage()).isEqualTo("boom");
    }

    @Test
    void reusesExistingReelPackageWhenNotRegenerating() {
        ReelPackage existing = ReelPackage.success(article, "h", "s", "c", "t", "cta", "[]");
        when(reelPackageRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId)).thenReturn(Optional.of(existing));

        ReelResponse response = service.generate(articleId, false);

        assertThat(response.hook()).isEqualTo("h");
        verifyNoInteractions(openAiClient);
    }
}
