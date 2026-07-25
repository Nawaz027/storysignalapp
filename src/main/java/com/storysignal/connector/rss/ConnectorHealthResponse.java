package com.storysignal.connector.rss;

import java.time.Instant;

public record ConnectorHealthResponse(
        String sourceName,
        String status,
        Instant lastAttemptAt,
        Instant lastSuccessAt,
        Instant lastFailureAt,
        int consecutiveFailures,
        String lastErrorMessage,
        Integer lastFetchedCount) {

    /** 1-2 consecutive failures is a blip; 3+ is a pattern worth investigating. */
    private static final int DEGRADED_THRESHOLD = 1;
    private static final int DOWN_THRESHOLD = 3;

    public static ConnectorHealthResponse from(ConnectorHealth health) {
        String status = health.getConsecutiveFailures() >= DOWN_THRESHOLD ? "DOWN"
                : health.getConsecutiveFailures() >= DEGRADED_THRESHOLD ? "DEGRADED"
                : "HEALTHY";
        return new ConnectorHealthResponse(
                health.getSourceName(),
                status,
                health.getLastAttemptAt(),
                health.getLastSuccessAt(),
                health.getLastFailureAt(),
                health.getConsecutiveFailures(),
                health.getLastErrorMessage(),
                health.getLastFetchedCount());
    }
}
