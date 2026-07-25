package com.storysignal.ai.dto;

import java.util.List;

/**
 * Shape of the strict-JSON payload returned by OpenAI for the editorial-analysis prompt.
 */
public record AnalysisResult(
        Boolean shouldCover,
        Integer opportunityScore,
        String whyPeopleCare,
        List<String> bestAudience,
        String emotion,
        String urgency,
        String shelfLife,
        String bestHook) {
}
