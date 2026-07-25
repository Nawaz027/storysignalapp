package com.storysignal.ai.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;
import com.storysignal.ai.entity.AIAnalysis;
import java.time.Instant;
import java.util.UUID;

public record AnalysisResponse(
        UUID id,
        UUID articleId,
        Boolean shouldCover,
        Integer opportunityScore,
        String whyPeopleCare,
        @JsonRawValue String bestAudience,
        String emotion,
        String urgency,
        String shelfLife,
        String bestHook,
        String status,
        String errorMessage,
        Instant createdAt) {

    public static AnalysisResponse from(AIAnalysis analysis) {
        return new AnalysisResponse(
                analysis.getId(),
                analysis.getArticle().getId(),
                analysis.getShouldCover(),
                analysis.getOpportunityScore(),
                analysis.getWhyPeopleCare(),
                analysis.getBestAudience() != null ? analysis.getBestAudience() : "[]",
                analysis.getEmotion(),
                analysis.getUrgency(),
                analysis.getShelfLife(),
                analysis.getBestHook(),
                analysis.getStatus(),
                analysis.getErrorMessage(),
                analysis.getCreatedAt());
    }
}
