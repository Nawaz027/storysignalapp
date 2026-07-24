package com.storysignal.ai.dto;

import com.storysignal.ai.entity.AIAnalysis;
import java.time.Instant;
import java.util.UUID;

public record AnalysisResponse(
        UUID id,
        UUID articleId,
        Integer consumerScore,
        Integer viralScore,
        Boolean shouldMakeVideo,
        String whyPeopleCare,
        String audience,
        String emotion,
        String hook,
        String status,
        String errorMessage,
        Instant createdAt) {

    public static AnalysisResponse from(AIAnalysis analysis) {
        return new AnalysisResponse(
                analysis.getId(),
                analysis.getArticle().getId(),
                analysis.getConsumerScore(),
                analysis.getViralScore(),
                analysis.getShouldMakeVideo(),
                analysis.getWhyPeopleCare(),
                analysis.getAudience(),
                analysis.getEmotion(),
                analysis.getHook(),
                analysis.getStatus(),
                analysis.getErrorMessage(),
                analysis.getCreatedAt());
    }
}
