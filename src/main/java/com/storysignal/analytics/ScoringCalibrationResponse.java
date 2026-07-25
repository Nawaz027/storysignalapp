package com.storysignal.analytics;

public record ScoringCalibrationResponse(
        int sampleSize,
        boolean insufficientData,
        Double correlationWithViews,
        Double correlationWithSaves,
        String message) {
}
