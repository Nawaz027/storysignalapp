package com.storysignal.dashboard;

import java.time.Instant;
import java.util.UUID;

/**
 * Spring Data JPA interface projection for the ranked-dashboard native query.
 */
public interface DashboardArticleProjection {

    UUID getArticleId();

    String getTitle();

    String getUrl();

    String getImageUrl();

    Instant getPublishedAt();

    Integer getConsumerScore();

    Integer getViralScore();

    Boolean getShouldMakeVideo();

    String getHook();
}
