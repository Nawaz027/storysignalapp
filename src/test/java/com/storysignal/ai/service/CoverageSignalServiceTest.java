package com.storysignal.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.storysignal.article.entity.Article;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class CoverageSignalServiceTest {

    private final CoverageSignalService service = new CoverageSignalService();

    @Test
    void flagsSameStoryFromADifferentSource() {
        Article target = article("Apple announces new iPhone with USB-C charging", "TechCrunch");
        Article sameStoryOtherSource = article("Apple announces new iPhone with USB-C charging today", "The Verge");

        List<String> matches = service.findOtherSourcesCoveringSameStory(target, List.of(sameStoryOtherSource));

        assertThat(matches).containsExactly("The Verge");
    }

    @Test
    void ignoresUnrelatedArticles() {
        Article target = article("Apple announces new iPhone with USB-C charging", "TechCrunch");
        Article unrelated = article("Google releases quarterly earnings report", "The Verge");

        List<String> matches = service.findOtherSourcesCoveringSameStory(target, List.of(unrelated));

        assertThat(matches).isEmpty();
    }

    @Test
    void ignoresArticlesFromTheSameSource() {
        Article target = article("Apple announces new iPhone with USB-C charging", "TechCrunch");
        Article sameSourceSameStory = article("Apple announces new iPhone with USB-C charging today", "TechCrunch");

        List<String> matches = service.findOtherSourcesCoveringSameStory(target, List.of(sameSourceSameStory));

        assertThat(matches).isEmpty();
    }

    @Test
    void ignoresItselfWhenPresentInCandidateList() {
        Article target = article("Apple announces new iPhone with USB-C charging", "TechCrunch");

        List<String> matches = service.findOtherSourcesCoveringSameStory(target, List.of(target));

        assertThat(matches).isEmpty();
    }

    private static Article article(String title, String source) {
        return new Article(title, "content", "summary", source,
                "https://example.com/" + title.hashCode(), null, Instant.now());
    }
}
