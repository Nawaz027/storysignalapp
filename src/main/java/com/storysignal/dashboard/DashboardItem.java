package com.storysignal.dashboard;

import java.time.Instant;
import java.util.UUID;

public record DashboardItem(
        UUID articleId,
        String title,
        String url,
        String imageUrl,
        Instant publishedAt,
        Integer consumerScore,
        Integer viralScore,
        Boolean shouldMakeVideo,
        String hook) {

    public static DashboardItem from(DashboardArticleProjection projection) {
        return new DashboardItem(
                projection.getArticleId(),
                projection.getTitle(),
                projection.getUrl(),
                projection.getImageUrl(),
                projection.getPublishedAt(),
                projection.getConsumerScore(),
                projection.getViralScore(),
                projection.getShouldMakeVideo(),
                projection.getHook());
    }
}
