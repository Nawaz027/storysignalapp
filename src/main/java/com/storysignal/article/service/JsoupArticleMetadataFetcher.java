package com.storysignal.article.service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class JsoupArticleMetadataFetcher implements ArticleMetadataFetcher {

    private static final Logger log = LoggerFactory.getLogger(JsoupArticleMetadataFetcher.class);
    private static final Duration FETCH_TIMEOUT = Duration.ofSeconds(8);

    private final WebClient rssWebClient;

    public JsoupArticleMetadataFetcher(WebClient rssWebClient) {
        this.rssWebClient = rssWebClient;
    }

    @Override
    public Optional<String> fetchOgDescription(String url) {
        try {
            byte[] html = rssWebClient.get()
                    .uri(url)
                    .retrieve()
                    .bodyToMono(byte[].class)
                    .block(FETCH_TIMEOUT);

            Document doc = Jsoup.parse(new String(html, StandardCharsets.UTF_8), url);
            String description = Optional.ofNullable(doc.selectFirst("meta[property=og:description]"))
                    .or(() -> Optional.ofNullable(doc.selectFirst("meta[name=description]")))
                    .map(meta -> meta.attr("content"))
                    .filter(content -> !content.isBlank())
                    .orElse(null);

            if (description == null) {
                log.debug("No og:description/meta description found: url={}", url);
            }
            return Optional.ofNullable(description);
        } catch (Exception e) {
            log.warn("Failed to fetch article metadata, falling back to RSS summary: url={} error={}",
                    url, e.getMessage());
            return Optional.empty();
        }
    }
}
