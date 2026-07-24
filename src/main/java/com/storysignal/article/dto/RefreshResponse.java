package com.storysignal.article.dto;

public record RefreshResponse(int totalFetched, int newArticles, int duplicatesSkipped) {
}
