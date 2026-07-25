package com.storysignal.generation.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storysignal.ai.entity.AIAnalysis;
import com.storysignal.ai.repository.AIAnalysisRepository;
import com.storysignal.ai.service.AiClient;
import com.storysignal.ai.service.AiModelProperties;
import com.storysignal.article.entity.Article;
import com.storysignal.article.repository.ArticleRepository;
import com.storysignal.common.exception.ResourceNotFoundException;
import com.storysignal.common.util.JsonTextUtils;
import com.storysignal.generation.dto.BatchGenerateItem;
import com.storysignal.generation.dto.ReelFormat;
import com.storysignal.generation.dto.ReelResponse;
import com.storysignal.generation.dto.ReelResult;
import com.storysignal.generation.entity.ReelPackage;
import com.storysignal.generation.prompt.ReelPromptBuilder;
import com.storysignal.generation.repository.ReelPackageRepository;
import java.util.ArrayList;
import java.util.List;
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
    private final AiClient aiClient;
    private final ReelPromptBuilder promptBuilder;
    private final AiModelProperties modelProperties;
    private final ObjectMapper objectMapper;
    private final ReelDisclosureProperties disclosureProperties;

    public ReelGenerationService(ArticleRepository articleRepository, AIAnalysisRepository analysisRepository,
                                  ReelPackageRepository reelPackageRepository, AiClient aiClient,
                                  ReelPromptBuilder promptBuilder, AiModelProperties modelProperties,
                                  ObjectMapper objectMapper, ReelDisclosureProperties disclosureProperties) {
        this.articleRepository = articleRepository;
        this.analysisRepository = analysisRepository;
        this.reelPackageRepository = reelPackageRepository;
        this.aiClient = aiClient;
        this.promptBuilder = promptBuilder;
        this.modelProperties = modelProperties;
        this.objectMapper = objectMapper;
        this.disclosureProperties = disclosureProperties;
    }

    public ReelResponse generate(UUID articleId, boolean regenerate, String fullContent, ReelFormat format) {
        Article article = articleRepository.findById(articleId)
                .orElseThrow(() -> new ResourceNotFoundException("Article not found: " + articleId));

        if (!regenerate) {
            var existing = reelPackageRepository.findFirstByArticleIdOrderByCreatedAtDesc(articleId);
            if (existing.isPresent()) {
                return toResponse(existing.get());
            }
        }

        ReelPackage reelPackage;
        long startedAt = System.currentTimeMillis();
        try {
            var analysis = analysisRepository
                    .findFirstByArticleIdAndStatusOrderByCreatedAtDesc(articleId, AIAnalysis.STATUS_SUCCESS)
                    .orElse(null);
            String prompt = promptBuilder.build(article, analysis, fullContent, format);
            String raw = aiClient.complete(modelProperties.generationModel(), prompt);
            ReelResult result = objectMapper.readValue(JsonTextUtils.stripMarkdownFences(raw), ReelResult.class);
            String hooksJson = objectMapper.writeValueAsString(result.hooks() != null ? result.hooks() : List.of());
            String brollJson = objectMapper.writeValueAsString(result.broll() != null ? result.broll() : List.of());
            reelPackage = ReelPackage.success(article, hooksJson, result.script(), result.caption(),
                    result.thumbnail(), result.cta(), brollJson, format.name());
            log.info("Reel generation succeeded: articleId={} format={} latencyMs={}", articleId, format,
                    System.currentTimeMillis() - startedAt);
        } catch (Exception e) {
            log.error("Reel generation failed: articleId={} format={} latencyMs={}", articleId, format,
                    System.currentTimeMillis() - startedAt, e);
            reelPackage = ReelPackage.failed(article, format.name(), e.getMessage());
        }

        reelPackageRepository.save(reelPackage);
        return toResponse(reelPackage);
    }

    /**
     * Generates a reel for each item, one at a time. An item that fails outright (e.g. unknown
     * articleId) is logged and skipped — same "one bad item doesn't stop the rest" behavior as
     * {@code ArticleRefreshService} — so the returned list may be shorter than the input.
     */
    public List<ReelResponse> batchGenerate(List<BatchGenerateItem> items, boolean regenerate, ReelFormat format) {
        List<ReelResponse> responses = new ArrayList<>();
        for (BatchGenerateItem item : items) {
            try {
                responses.add(generate(item.articleId(), regenerate, item.fullContent(), format));
            } catch (Exception e) {
                log.error("Batch item failed, continuing: articleId={}", item.articleId(), e);
            }
        }
        return responses;
    }

    private ReelResponse toResponse(ReelPackage reelPackage) {
        String disclosureNote = disclosureProperties.enabled() ? disclosureProperties.text() : null;
        return ReelResponse.from(reelPackage, disclosureNote);
    }
}
