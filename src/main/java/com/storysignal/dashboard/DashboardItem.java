package com.storysignal.dashboard;

import java.time.Instant;
import java.util.UUID;

public record DashboardItem(
        UUID articleId,
        String title,
        String url,
        String imageUrl,
        Instant publishedAt,
        Boolean shouldCover,
        Integer opportunityScore,
        String bestHook) {

    public static DashboardItem from(DashboardArticleProjection projection) {
        return new DashboardItem(
                projection.getArticleId(),
                projection.getTitle(),
                projection.getUrl(),
                projection.getImageUrl(),
                projection.getPublishedAt(),
                projection.getShouldCover(),
                projection.getOpportunityScore(),
                projection.getBestHook());
    }
}
