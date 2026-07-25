package com.storysignal.article.dto;

import com.storysignal.article.entity.Article;
import java.time.Instant;
import java.util.UUID;

public record ArticleResponse(
        UUID id,
        String title,
        String content,
        String summary,
        String source,
        String url,
        String imageUrl,
        Instant publishedAt,
        String status,
        Instant createdAt) {

    public static ArticleResponse from(Article article) {
        return new ArticleResponse(
                article.getId(),
                article.getTitle(),
                article.getContent(),
                article.getSummary(),
                article.getSource(),
                article.getUrl(),
                article.getImageUrl(),
                article.getPublishedAt(),
                article.getStatus(),
                article.getCreatedAt());
    }
}
