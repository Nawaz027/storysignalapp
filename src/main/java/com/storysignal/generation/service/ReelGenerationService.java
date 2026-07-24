package com.storysignal.generation.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storysignal.ai.repository.AIAnalysisRepository;
import com.storysignal.ai.service.OpenAiClient;
import com.storysignal.ai.service.OpenAiProperties;
import com.storysignal.article.entity.Article;
import com.storysignal.article.repository.ArticleRepository;
import com.storysignal.common.exception.ResourceNotFoundException;
import com.storysignal.common.util.JsonTextUtils;
import com.storysignal.generation.dto.ReelResponse;
import com.storysignal.generation.dto.ReelResult;
import com.storysignal.generation.entity.ReelPackage;
import com.storysignal.generation.prompt.ReelPromptBuilder;
import com.storysignal.generation.repository.ReelPackageRepository;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ReelGenerationService {

    private static final Logger log = LoggerFactory.getLogger(ReelGenerationService.class);

    private final ArticleRepository articleRepository;
    private final AIAnalysisRepository analysisRepository;
    private final ReelPackageRepository reelPackageRepository;
    private final OpenAiClient openAiClient;
    private final ReelPromptBuilder promptBuilder;
    private final OpenAiProperties openAiProperties;
    private final ObjectMapper objectMapper;

    public ReelGenerationService(ArticleRepository articleRepository, AIAnalysisRepository analysisRepository,
                                  ReelPackageRepository reelPackageRepository, OpenAiClient openAiClient,
                                  ReelPromptBuilder promptBuilder, OpenAiProperties openAiProperties,
                                  ObjectMapper objectMapper) {
        this.articleRepository = articleRepository;
        this.analysisRepository = analysisRepository;
        this.reelPackageRepository = reelPackageRepository;
        this.openAiClient = openAiClient;
        this.promptBuilder = promptBuilder;
        this.openAiProperties = openAiProperties;
        this.objectMapper = objectMapper;
    }

    public ReelResponse generate(UUID articleId, boolean regenerate) {
        Article article = articleRepository.findById(articleId)
                .orElseThrow(() -> new ResourceNotFoundException("Article not found: " + articleId));

        if (!regenerate) {
            var existing = reelPackageRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId);
            if (existing.isPresent()) {
                return ReelResponse.from(existing.get());
            }
        }

        ReelPackage reelPackage;
        long startedAt = System.currentTimeMillis();
        try {
            var analysis = analysisRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId).orElse(null);
            String prompt = promptBuilder.build(article, analysis);
            String raw = openAiClient.complete(openAiProperties.model().generation(), prompt);
            ReelResult result = objectMapper.readValue(JsonTextUtils.stripMarkdownFences(raw), ReelResult.class);
            String brollJson = objectMapper.writeValueAsString(result.broll() != null ? result.broll() : java.util.List.of());
            reelPackage = ReelPackage.success(article, result.hook(), result.script(), result.caption(),
                    result.thumbnail(), result.cta(), brollJson);
            log.info("Reel generation succeeded: articleId={} latencyMs={}", articleId,
                    System.currentTimeMillis() - startedAt);
        } catch (Exception e) {
            log.error("Reel generation failed: articleId={} latencyMs={}", articleId,
                    System.currentTimeMillis() - startedAt, e);
            reelPackage = ReelPackage.failed(article, e.getMessage());
        }

        reelPackageRepository.save(reelPackage);
        return ReelResponse.from(reelPackage);
    }
}
