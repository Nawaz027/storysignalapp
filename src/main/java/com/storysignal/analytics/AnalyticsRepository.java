package com.storysignal.analytics;

import com.storysignal.generation.entity.ReelPerformance;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/**
 * Query-only repository (not a full CRUD repository), same pattern as
 * {@code dashboard.DashboardRepository} — a "latest performance snapshot per reel" join that
 * doesn't fit a simple derived query.
 */
public interface AnalyticsRepository extends Repository<ReelPerformance, UUID> {

    /**
     * Every reel that has at least one recorded performance snapshot, with its latest snapshot
     * and (if the article was analyzed) the {@code opportunityScore} that was predicted for it —
     * the raw data both the leaderboard and the scoring-calibration report are built from.
     * {@code opportunityScore} is a LEFT JOIN: a reel generated without a prior successful
     * analysis still shows up, just with a null score.
     */
    @Query(value = """
            SELECT rp.id AS reelPackageId, art.id AS articleId, art.title AS articleTitle,
                   rp.format AS format, aa.opportunity_score AS opportunityScore,
                   latest.views AS views, latest.likes AS likes,
                   latest.saves AS saves, latest.shares AS shares, latest.created_at AS recordedAt
            FROM reel_package rp
            JOIN articles art ON art.id = rp.article_id
            LEFT JOIN ai_analysis aa ON aa.article_id = rp.article_id AND aa.status = 'SUCCESS'
            JOIN (
                SELECT DISTINCT ON (reel_package_id) reel_package_id, views, likes, saves, shares, created_at
                FROM reel_performance
                ORDER BY reel_package_id, created_at DESC
            ) latest ON latest.reel_package_id = rp.id
            ORDER BY latest.views DESC NULLS LAST, latest.saves DESC NULLS LAST
            """, nativeQuery = true)
    List<TopPerformingProjection> findTopPerforming();
}
