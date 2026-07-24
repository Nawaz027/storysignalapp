package com.storysignal.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storysignal.ai.dto.AnalysisResponse;
import com.storysignal.ai.dto.AnalysisResult;
import com.storysignal.ai.entity.AIAnalysis;
import com.storysignal.ai.prompt.AnalysisPromptBuilder;
import com.storysignal.ai.repository.AIAnalysisRepository;
import com.storysignal.article.entity.Article;
import com.storysignal.article.repository.ArticleRepository;
import com.storysignal.common.exception.ResourceNotFoundException;
import com.storysignal.common.util.JsonTextUtils;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AiAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(AiAnalysisService.class);

    private final ArticleRepository articleRepository;
    private final AIAnalysisRepository analysisRepository;
    private final OpenAiClient openAiClient;
    private final AnalysisPromptBuilder promptBuilder;
    private final OpenAiProperties openAiProperties;
    private final ObjectMapper objectMapper;

    public AiAnalysisService(ArticleRepository articleRepository, AIAnalysisRepository analysisRepository,
                              OpenAiClient openAiClient, AnalysisPromptBuilder promptBuilder,
                              OpenAiProperties openAiProperties, ObjectMapper objectMapper) {
        this.articleRepository = articleRepository;
        this.analysisRepository = analysisRepository;
        this.openAiClient = openAiClient;
        this.promptBuilder = promptBuilder;
        this.openAiProperties = openAiProperties;
        this.objectMapper = objectMapper;
    }

    public AnalysisResponse analyze(UUID articleId, boolean regenerate) {
        Article article = articleRepository.findById(articleId)
                .orElseThrow(() -> new ResourceNotFoundException("Article not found: " + articleId));

        if (!regenerate) {
            var existing = analysisRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId);
            if (existing.isPresent()) {
                return AnalysisResponse.from(existing.get());
            }
        }

        AIAnalysis analysis;
        long startedAt = System.currentTimeMillis();
        try {
            String prompt = promptBuilder.build(article);
            String raw = openAiClient.complete(openAiProperties.model().analysis(), prompt);
            AnalysisResult result = objectMapper.readValue(JsonTextUtils.stripMarkdownFences(raw), AnalysisResult.class);
            analysis = AIAnalysis.success(article, result.consumerScore(), result.viralScore(),
                    result.shouldMakeVideo(), result.whyPeopleCare(), result.audience(), result.emotion(),
                    result.hook());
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
}
