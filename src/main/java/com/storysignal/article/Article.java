package com.storysignal.article;

import com.storysignal.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "articles")
@Getter
@Setter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
public class Article extends BaseEntity {

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, unique = true)
    private String url;

    @Column
    private String source;

    @Column(name = "external_id")
    private String externalId;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(columnDefinition = "text")
    private String summary;

    public Article(String title, String url, String source, String externalId, Instant publishedAt, String summary) {
        this.title = title;
        this.url = url;
        this.source = source;
        this.externalId = externalId;
        this.publishedAt = publishedAt;
        this.summary = summary;
    }
}
