package com.storysignal.connector.rss;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.storysignal.article.dto.ArticleDTO;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClient.RequestHeadersSpec;
import org.springframework.web.reactive.function.client.WebClient.RequestHeadersUriSpec;
import org.springframework.web.reactive.function.client.WebClient.ResponseSpec;
import reactor.core.publisher.Mono;

class RssSourceConnectorTest {

    private static final String FEED_XML = """
            <?xml version="1.0"?>
            <rss version="2.0">
              <channel>
                <title>Test Feed</title>
                <item>
                  <title>Sample Article</title>
                  <link>https://example.com/sample-article</link>
                  <description>A short summary</description>
                  <pubDate>Mon, 01 Jan 2024 10:00:00 GMT</pubDate>
                </item>
              </channel>
            </rss>
            """;

    @SuppressWarnings("unchecked")
    @Test
    void parsesFeedEntriesIntoArticleDtos() {
        WebClient webClient = mock(WebClient.class);
        RequestHeadersUriSpec<?> uriSpec = mock(RequestHeadersUriSpec.class);
        RequestHeadersSpec<?> headersSpec = mock(RequestHeadersSpec.class);
        ResponseSpec responseSpec = mock(ResponseSpec.class);

        when(webClient.get()).thenReturn((RequestHeadersUriSpec) uriSpec);
        when(uriSpec.uri("https://example.com/feed")).thenReturn((RequestHeadersSpec) headersSpec);
        when(headersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(byte[].class))
                .thenReturn(Mono.just(FEED_XML.getBytes(StandardCharsets.UTF_8)));

        RssSourceConnector connector = new RssSourceConnector("TestSource", "https://example.com/feed", webClient);

        List<ArticleDTO> articles = connector.fetchLatest();

        assertThat(articles).hasSize(1);
        ArticleDTO article = articles.get(0);
        assertThat(article.title()).isEqualTo("Sample Article");
        assertThat(article.url()).isEqualTo("https://example.com/sample-article");
        assertThat(article.summary()).isEqualTo("A short summary");
        assertThat(article.source()).isEqualTo("TestSource");
        assertThat(article.publishedAt()).isEqualTo(Instant.parse("2024-01-01T10:00:00Z"));
    }

    @Test
    void nameMatchesConfiguredSource() {
        WebClient webClient = mock(WebClient.class);
        RssSourceConnector connector = new RssSourceConnector("TechCrunch", "https://techcrunch.com/feed/", webClient);

        assertThat(connector.getName()).isEqualTo("TechCrunch");
    }
}
