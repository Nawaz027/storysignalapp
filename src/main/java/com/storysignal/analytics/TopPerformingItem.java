package com.storysignal.analytics;

import java.time.Instant;
import java.util.UUID;

public record TopPerformingItem(
        UUID reelPackageId,
        UUID articleId,
        String articleTitle,
        String format,
        Integer opportunityScore,
        Integer views,
        Integer likes,
        Integer saves,
        Integer shares,
        Instant recordedAt) {

    public static TopPerformingItem from(TopPerformingProjection projection) {
        return new TopPerformingItem(
                projection.getReelPackageId(),
                projection.getArticleId(),
                projection.getArticleTitle(),
                projection.getFormat(),
                projection.getOpportunityScore(),
                projection.getViews(),
                projection.getLikes(),
                projection.getSaves(),
                projection.getShares(),
                projection.getRecordedAt());
    }
}
