package com.storysignal.article.entity;

import com.storysignal.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "articles")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Article extends BaseEntity {

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_ANALYZED = "ANALYZED";

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "text")
    private String content;

    @Column(columnDefinition = "text")
    private String summary;

    @Column
    private String source;

    @Column(nullable = false, unique = true)
    private String url;

    @Column(name = "image_url")
    private String imageUrl;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(nullable = false)
    private String status = STATUS_PENDING;

    public Article(String title, String content, String summary, String source, String url,
                    String imageUrl, Instant publishedAt) {
        this.title = title;
        this.content = content;
        this.summary = summary;
        this.source = source;
        this.url = url;
        this.imageUrl = imageUrl;
        this.publishedAt = publishedAt;
    }
}
