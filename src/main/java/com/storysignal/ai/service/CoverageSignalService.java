package com.storysignal.ai.service;

import com.storysignal.article.entity.Article;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * A cross-source "is anyone else covering this?" signal, computed purely from articles already
 * ingested from our own configured RSS feeds — a simple keyword-overlap heuristic on titles, not
 * real story clustering. Deliberately does NOT check what other creators have posted on
 * Instagram/YouTube — that would mean scraping competitor social accounts, which isn't something
 * this fetches.
 */
@Component
public class CoverageSignalService {

    private static final double OVERLAP_THRESHOLD = 0.4;

    private static final Set<String> STOPWORDS = Set.of(
            "a", "an", "the", "of", "in", "on", "for", "to", "and", "or", "is", "are", "with", "at",
            "by", "from", "its", "new", "how", "what", "why", "after", "before", "over", "into", "as",
            "this", "that", "will", "can", "could", "your", "you", "now", "just", "than", "more",
            "up", "out", "vs", "has", "have", "was", "were", "but", "not", "all", "get", "gets");

    /**
     * @return distinct source names (excluding {@code target}'s own source) whose recent article
     *         titles look like the same story, per a simple keyword-overlap heuristic.
     */
    public List<String> findOtherSourcesCoveringSameStory(Article target, List<Article> recentArticles) {
        Set<String> targetTokens = tokenize(target.getTitle());
        if (targetTokens.isEmpty()) {
            return List.of();
        }

        List<String> matches = new ArrayList<>();
        for (Article candidate : recentArticles) {
            if (target.getId() != null && target.getId().equals(candidate.getId())) {
                continue;
            }
            if (candidate.getSource() != null && candidate.getSource().equals(target.getSource())) {
                continue;
            }
            Set<String> candidateTokens = tokenize(candidate.getTitle());
            if (candidateTokens.isEmpty()) {
                continue;
            }
            if (jaccard(targetTokens, candidateTokens) >= OVERLAP_THRESHOLD) {
                matches.add(candidate.getSource());
            }
        }
        return matches.stream().distinct().toList();
    }

    private Set<String> tokenize(String title) {
        if (title == null || title.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(title.toLowerCase().replaceAll("[^a-z0-9\\s]", "").split("\\s+"))
                .filter(word -> word.length() > 3 && !STOPWORDS.contains(word))
                .collect(Collectors.toSet());
    }

    private double jaccard(Set<String> a, Set<String> b) {
        Set<String> intersection = new HashSet<>(a);
        intersection.retainAll(b);
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        return union.isEmpty() ? 0.0 : (double) intersection.size() / union.size();
    }
}
