package com.storysignal.generation.entity;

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
@Table(name = "reel_package")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReelPackage extends BaseEntity {

    public static final String STATUS_SUCCESS = "SUCCESS";
    public static final String STATUS_FAILED = "FAILED";

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "article_id", nullable = false)
    private Article article;

    @Column(name = "hooks_json", columnDefinition = "text")
    private String hooksJson;

    @Column(columnDefinition = "text")
    private String script;

    @Column(columnDefinition = "text")
    private String caption;

    @Column(columnDefinition = "text")
    private String thumbnail;

    @Column(name = "call_to_action", columnDefinition = "text")
    private String callToAction;

    @Column(name = "broll_json", columnDefinition = "text")
    private String brollJson;

    @Column(nullable = false)
    private String format;

    @Column(nullable = false)
    private String status;

    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;

    private ReelPackage(Article article, String hooksJson, String script, String caption, String thumbnail,
                         String callToAction, String brollJson, String format, String status, String errorMessage) {
        this.article = article;
        this.hooksJson = hooksJson;
        this.script = script;
        this.caption = caption;
        this.thumbnail = thumbnail;
        this.callToAction = callToAction;
        this.brollJson = brollJson;
        this.format = format;
        this.status = status;
        this.errorMessage = errorMessage;
    }

    public static ReelPackage success(Article article, String hooksJson, String script, String caption,
                                       String thumbnail, String callToAction, String brollJson, String format) {
        return new ReelPackage(article, hooksJson, script, caption, thumbnail, callToAction, brollJson,
                format, STATUS_SUCCESS, null);
    }

    public static ReelPackage failed(Article article, String format, String errorMessage) {
        return new ReelPackage(article, null, null, null, null, null, null, format, STATUS_FAILED, errorMessage);
    }
}
