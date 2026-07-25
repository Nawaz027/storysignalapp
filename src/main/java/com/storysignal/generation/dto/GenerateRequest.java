package com.storysignal.generation.dto;

/**
 * Optional body for {@code POST /articles/{id}/generate}. RSS only ever gives an excerpt, so the
 * caller can paste the full article text here (read from the article's own link) to have the
 * reel generated from the real thing instead of the stored excerpt. Not persisted — used for
 * this call only.
 */
public record GenerateRequest(String fullContent) {
}
