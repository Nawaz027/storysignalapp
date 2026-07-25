package com.storysignal.analytics;

import java.time.Instant;
import java.util.UUID;

/**
 * Spring Data JPA interface projection for the top-performing-reels native query.
 */
public interface TopPerformingProjection {

    UUID getReelPackageId();

    UUID getArticleId();

    String getArticleTitle();

    String getFormat();

    Integer getOpportunityScore();

    Integer getViews();

    Integer getLikes();

    Integer getSaves();

    Integer getShares();

    Instant getRecordedAt();
}
