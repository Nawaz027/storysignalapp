package com.storysignal.ai.dto;

/**
 * Shape of the strict-JSON payload returned by OpenAI for the analysis prompt.
 */
public record AnalysisResult(
        Integer consumerScore,
        Integer viralScore,
        Boolean shouldMakeVideo,
        String whyPeopleCare,
        String audience,
        String emotion,
        String hook) {
}
