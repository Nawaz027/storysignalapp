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

    @Column(name = "consumer_score")
    private Integer consumerScore;

    @Column(name = "viral_score")
    private Integer viralScore;

    @Column(name = "should_make_video")
    private Boolean shouldMakeVideo;

    @Column(name = "why_people_care", columnDefinition = "text")
    private String whyPeopleCare;

    @Column
    private String audience;

    @Column
    private String emotion;

    @Column(columnDefinition = "text")
    private String hook;

    @Column(nullable = false)
    private String status;

    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;

    private AIAnalysis(Article article, Integer consumerScore, Integer viralScore, Boolean shouldMakeVideo,
                        String whyPeopleCare, String audience, String emotion, String hook,
                        String status, String errorMessage) {
        this.article = article;
        this.consumerScore = consumerScore;
        this.viralScore = viralScore;
        this.shouldMakeVideo = shouldMakeVideo;
        this.whyPeopleCare = whyPeopleCare;
        this.audience = audience;
        this.emotion = emotion;
        this.hook = hook;
        this.status = status;
        this.errorMessage = errorMessage;
    }

    public static AIAnalysis success(Article article, Integer consumerScore, Integer viralScore,
                                      Boolean shouldMakeVideo, String whyPeopleCare, String audience,
                                      String emotion, String hook) {
        return new AIAnalysis(article, consumerScore, viralScore, shouldMakeVideo, whyPeopleCare,
                audience, emotion, hook, STATUS_SUCCESS, null);
    }

    public static AIAnalysis failed(Article article, String errorMessage) {
        return new AIAnalysis(article, null, null, null, null, null, null, null, STATUS_FAILED, errorMessage);
    }
}
