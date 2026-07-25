package com.storysignal.article.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClient.RequestHeadersSpec;
import org.springframework.web.reactive.function.client.WebClient.RequestHeadersUriSpec;
import org.springframework.web.reactive.function.client.WebClient.ResponseSpec;
import reactor.core.publisher.Mono;

class JsoupArticleMetadataFetcherTest {

    private static final String URL = "https://example.com/article";

    @SuppressWarnings("unchecked")
    private WebClient webClientReturning(String html) {
        WebClient webClient = mock(WebClient.class);
        RequestHeadersUriSpec<?> uriSpec = mock(RequestHeadersUriSpec.class);
        RequestHeadersSpec<?> headersSpec = mock(RequestHeadersSpec.class);
        ResponseSpec responseSpec = mock(ResponseSpec.class);

        when(webClient.get()).thenReturn((RequestHeadersUriSpec) uriSpec);
        when(uriSpec.uri(URL)).thenReturn((RequestHeadersSpec) headersSpec);
        when(headersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(byte[].class))
                .thenReturn(Mono.just(html.getBytes(StandardCharsets.UTF_8)));
        return webClient;
    }

    @Test
    void prefersOgDescriptionOverMetaDescription() {
        String html = """
                <html><head>
                  <meta name="description" content="the generic meta description" />
                  <meta property="og:description" content="the punchier og description" />
                </head><body></body></html>
                """;
        JsoupArticleMetadataFetcher fetcher = new JsoupArticleMetadataFetcher(webClientReturning(html));

        Optional<String> result = fetcher.fetchOgDescription(URL);

        assertThat(result).contains("the punchier og description");
    }

    @Test
    void fallsBackToMetaDescriptionWhenNoOgTag() {
        String html = """
                <html><head>
                  <meta name="description" content="only the generic meta description" />
                </head><body></body></html>
                """;
        JsoupArticleMetadataFetcher fetcher = new JsoupArticleMetadataFetcher(webClientReturning(html));

        Optional<String> result = fetcher.fetchOgDescription(URL);

        assertThat(result).contains("only the generic meta description");
    }

    @Test
    void returnsEmptyWhenNeitherTagPresent() {
        String html = "<html><head></head><body>no meta tags here</body></html>";
        JsoupArticleMetadataFetcher fetcher = new JsoupArticleMetadataFetcher(webClientReturning(html));

        Optional<String> result = fetcher.fetchOgDescription(URL);

        assertThat(result).isEmpty();
    }

    @Test
    void returnsEmptyWithoutThrowingWhenFetchFails() {
        WebClient webClient = mock(WebClient.class);
        when(webClient.get()).thenThrow(new RuntimeException("network error"));
        JsoupArticleMetadataFetcher fetcher = new JsoupArticleMetadataFetcher(webClient);

        Optional<String> result = fetcher.fetchOgDescription(URL);

        assertThat(result).isEmpty();
    }
}
