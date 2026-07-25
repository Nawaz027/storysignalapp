package com.storysignal.ai.entity;

import com.storysignal.article.entity.Article;
import com.storysignal.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Editorial evaluation of an article: is it worth covering, and why. Deliberately does not
 * contain script/caption/thumbnail content — that's {@code generation.entity.ReelPackage}'s job.
 */
@Entity
@Table(name = "ai_analysis")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AIAnalysis extends BaseEntity {

    public static final String STATUS_SUCCESS = "SUCCESS";
    public static final String STATUS_FAILED = "FAILED";

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "article_id", nullable = false)
    private Article article;

    @Column(name = "should_cover")
    private Boolean shouldCover;

    @Column(name = "opportunity_score")
    private Integer opportunityScore;

    @Column(name = "why_people_care", columnDefinition = "text")
    private String whyPeopleCare;

    @Column(name = "best_audience", columnDefinition = "text")
    private String bestAudience;

    @Column
    private String emotion;

    @Column
    private String urgency;

    @Column(name = "shelf_life")
    private String shelfLife;

    @Column(name = "best_hook", columnDefinition = "text")
    private String bestHook;

    @Column(nullable = false)
    private String status;

    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;

    private AIAnalysis(Article article, Boolean shouldCover, Integer opportunityScore, String whyPeopleCare,
                        String bestAudience, String emotion, String urgency, String shelfLife, String bestHook,
                        String status, String errorMessage) {
        this.article = article;
        this.shouldCover = shouldCover;
        this.opportunityScore = opportunityScore;
        this.whyPeopleCare = whyPeopleCare;
        this.bestAudience = bestAudience;
        this.emotion = emotion;
        this.urgency = urgency;
        this.shelfLife = shelfLife;
        this.bestHook = bestHook;
        this.status = status;
        this.errorMessage = errorMessage;
    }

    public static AIAnalysis success(Article article, Boolean shouldCover, Integer opportunityScore,
                                      String whyPeopleCare, String bestAudience, String emotion,
                                      String urgency, String shelfLife, String bestHook) {
        return new AIAnalysis(article, shouldCover, opportunityScore, whyPeopleCare, bestAudience,
                emotion, urgency, shelfLife, bestHook, STATUS_SUCCESS, null);
    }

    public static AIAnalysis failed(Article article, String errorMessage) {
        return new AIAnalysis(article, null, null, null, null, null, null, null, null,
                STATUS_FAILED, errorMessage);
    }
}
