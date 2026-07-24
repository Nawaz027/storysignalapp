package com.storysignal.article.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.storysignal.article.dto.ArticleDTO;
import com.storysignal.article.dto.RefreshResponse;
import com.storysignal.article.entity.Article;
import com.storysignal.article.repository.ArticleRepository;
import com.storysignal.connector.rss.RssConnectorProperties;
import com.storysignal.connector.rss.SourceConnector;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ArticleRefreshServiceTest {

    private static final RssConnectorProperties PROPERTIES = new RssConnectorProperties(List.of(), 7);

    @Test
    void continuesWhenOneConnectorFailsAndDedupesByUrl() {
        SourceConnector working = mock(SourceConnector.class);
        when(working.getName()).thenReturn("Working");
        when(working.fetchLatest()).thenReturn(List.of(
                new ArticleDTO("New", "content", "summary", "Working", "https://example.com/new", null, Instant.now()),
                new ArticleDTO("Existing", "content", "summary", "Working", "https://example.com/existing", null, Instant.now())));

        SourceConnector broken = mock(SourceConnector.class);
        when(broken.getName()).thenReturn("Broken");
        when(broken.fetchLatest()).thenThrow(new RuntimeException("feed down"));

        ArticleRepository articleRepository = mock(ArticleRepository.class);
        when(articleRepository.findByUrl("https://example.com/new")).thenReturn(Optional.empty());
        when(articleRepository.findByUrl("https://example.com/existing")).thenReturn(Optional.of(mock(Article.class)));

        ArticleRefreshService service = new ArticleRefreshService(List.of(working, broken), articleRepository, PROPERTIES);

        RefreshResponse response = service.refresh();

        assertThat(response.totalFetched()).isEqualTo(2);
        assertThat(response.newArticles()).isEqualTo(1);
        assertThat(response.duplicatesSkipped()).isEqualTo(1);
    }

    @Test
    void skipsArticlesWithoutAUrl() {
        SourceConnector connector = mock(SourceConnector.class);
        when(connector.getName()).thenReturn("NoUrl");
        when(connector.fetchLatest()).thenReturn(List.of(
                new ArticleDTO("No URL", "content", "summary", "NoUrl", null, null, Instant.now())));

        ArticleRepository articleRepository = mock(ArticleRepository.class);
        ArticleRefreshService service = new ArticleRefreshService(List.of(connector), articleRepository, PROPERTIES);

        RefreshResponse response = service.refresh();

        assertThat(response.newArticles()).isZero();
    }

    @Test
    void skipsArticlesOlderThanTheConfiguredWindow() {
        SourceConnector connector = mock(SourceConnector.class);
        when(connector.getName()).thenReturn("Mixed");
        when(connector.fetchLatest()).thenReturn(List.of(
                new ArticleDTO("Fresh", "content", "summary", "Mixed", "https://example.com/fresh",
                        null, Instant.now().minus(1, ChronoUnit.DAYS)),
                new ArticleDTO("Stale", "content", "summary", "Mixed", "https://example.com/stale",
                        null, Instant.now().minus(30, ChronoUnit.DAYS)),
                new ArticleDTO("Undated", "content", "summary", "Mixed", "https://example.com/undated",
                        null, null)));

        ArticleRepository articleRepository = mock(ArticleRepository.class);
        when(articleRepository.findByUrl(org.mockito.ArgumentMatchers.anyString())).thenReturn(Optional.empty());

        ArticleRefreshService service = new ArticleRefreshService(List.of(connector), articleRepository, PROPERTIES);

        RefreshResponse response = service.refresh();

        // "Fresh" and "Undated" (no date = benefit of the doubt) are kept; "Stale" is filtered out.
        assertThat(response.totalFetched()).isEqualTo(2);
        assertThat(response.newArticles()).isEqualTo(2);
    }
}
