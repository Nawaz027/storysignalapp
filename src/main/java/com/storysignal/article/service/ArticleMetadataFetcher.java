package com.storysignal.article.service;

import java.util.Optional;

/**
 * Best-effort fetch of a richer description straight from an article's own page — publishers
 * often write a punchier, more complete {@code og:description}/{@code meta description} than
 * what ends up in their RSS feed. Never throws: any failure (blocked, timeout, no such tag)
 * just means no enrichment, not a broken pipeline.
 */
public interface ArticleMetadataFetcher {

    Optional<String> fetchOgDescription(String url);
}
