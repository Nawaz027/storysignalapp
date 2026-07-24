package com.storysignal.dashboard;

import com.storysignal.ai.entity.AIAnalysis;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/**
 * Query-only repository (not a full CRUD repository) backing the dashboard ranking, which needs
 * a "latest successful analysis per article" join that doesn't fit a simple derived query.
 */
public interface DashboardRepository extends Repository<AIAnalysis, UUID> {

    @Query(value = """
            SELECT art.id AS articleId, art.title AS title, art.url AS url, art.image_url AS imageUrl,
                   art.published_at AS publishedAt, latest.consumer_score AS consumerScore,
                   latest.viral_score AS viralScore, latest.should_make_video AS shouldMakeVideo,
                   latest.hook AS hook
            FROM articles art
            JOIN (
                SELECT DISTINCT ON (article_id) article_id, consumer_score, viral_score,
                       should_make_video, hook, created_at
                FROM ai_analysis
                WHERE status = 'SUCCESS'
                ORDER BY article_id, created_at DESC
            ) latest ON latest.article_id = art.id
            ORDER BY latest.should_make_video DESC NULLS LAST,
                     latest.viral_score DESC NULLS LAST,
                     latest.consumer_score DESC NULLS LAST,
                     art.published_at DESC NULLS LAST
            """, nativeQuery = true)
    List<DashboardArticleProjection> findRanked();
}
