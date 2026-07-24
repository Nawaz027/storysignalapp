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
import com.storysignal.article.entity.Article;
import com.storysignal.article.repository.ArticleRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class AiAnalysisServiceTest {

    private ArticleRepository articleRepository;
    private AIAnalysisRepository analysisRepository;
    private OpenAiClient openAiClient;
    private AiAnalysisService service;

    private final UUID articleId = UUID.randomUUID();
    private Article article;

    @BeforeEach
    void setUp() {
        articleRepository = mock(ArticleRepository.class);
        analysisRepository = mock(AIAnalysisRepository.class);
        openAiClient = mock(OpenAiClient.class);
        AnalysisPromptBuilder promptBuilder = new AnalysisPromptBuilder();
        OpenAiProperties properties = new OpenAiProperties("test-key", new OpenAiProperties.Model("gpt-4.1-mini", "gpt-4.1-mini"));

        service = new AiAnalysisService(articleRepository, analysisRepository, openAiClient, promptBuilder,
                properties, new ObjectMapper());

        article = new Article("Title", "content", "summary", "TechCrunch",
                "https://example.com/a", null, Instant.now());
        when(articleRepository.findById(articleId)).thenReturn(Optional.of(article));
    }

    @Test
    void storesSuccessfulAnalysis() {
        when(analysisRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId)).thenReturn(Optional.empty());
        when(openAiClient.complete(anyString(), anyString())).thenReturn("""
                {"consumerScore":80,"viralScore":70,"shouldMakeVideo":true,"whyPeopleCare":"because",\
                "audience":"tech enthusiasts","emotion":"excitement","hook":"You won't believe this"}
                """);

        AnalysisResponse response = service.analyze(articleId, false);

        assertThat(response.consumerScore()).isEqualTo(80);
        assertThat(response.viralScore()).isEqualTo(70);
        assertThat(response.status()).isEqualTo(AIAnalysis.STATUS_SUCCESS);

        ArgumentCaptor<AIAnalysis> captor = ArgumentCaptor.forClass(AIAnalysis.class);
        verify(analysisRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(AIAnalysis.STATUS_SUCCESS);
    }

    @Test
    void storesFailureWhenOpenAiThrows() {
        when(analysisRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId)).thenReturn(Optional.empty());
        when(openAiClient.complete(anyString(), anyString())).thenThrow(new RuntimeException("boom"));

        AnalysisResponse response = service.analyze(articleId, false);

        assertThat(response.status()).isEqualTo(AIAnalysis.STATUS_FAILED);
        assertThat(response.errorMessage()).isEqualTo("boom");
    }

    @Test
    void reusesExistingAnalysisWhenNotRegenerating() {
        AIAnalysis existing = AIAnalysis.success(article, 50, 50, true, "why", "aud", "emo", "hook");
        when(analysisRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId)).thenReturn(Optional.of(existing));

        AnalysisResponse response = service.analyze(articleId, false);

        assertThat(response.consumerScore()).isEqualTo(50);
        verifyNoInteractions(openAiClient);
    }

    @Test
    void callsOpenAiAgainWhenRegenerating() {
        AIAnalysis existing = AIAnalysis.success(article, 50, 50, true, "why", "aud", "emo", "hook");
        when(analysisRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId)).thenReturn(Optional.of(existing));
        when(openAiClient.complete(anyString(), anyString())).thenReturn("""
                {"consumerScore":90,"viralScore":90,"shouldMakeVideo":true,"whyPeopleCare":"x",\
                "audience":"y","emotion":"z","hook":"w"}
                """);

        AnalysisResponse response = service.analyze(articleId, true);

        assertThat(response.consumerScore()).isEqualTo(90);
    }
}
