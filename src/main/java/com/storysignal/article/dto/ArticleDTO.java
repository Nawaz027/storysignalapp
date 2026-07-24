package com.storysignal.article.dto;

import java.time.Instant;

/**
 * Transfer object produced by a {@code SourceConnector} before an article is persisted.
 */
public record ArticleDTO(
        String title,
        String content,
        String summary,
        String source,
        String url,
        String imageUrl,
        Instant publishedAt) {
}
