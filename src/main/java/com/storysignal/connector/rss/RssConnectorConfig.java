package com.storysignal.connector.rss;

import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
@EnableConfigurationProperties(RssConnectorProperties.class)
public class RssConnectorConfig {

    private static final String BROWSER_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) "
                    + "Chrome/120.0 Safari/537.36";

    // Full-content RSS feeds can exceed WebClient's 256KB default in-memory buffer limit.
    private static final int MAX_FEED_BYTES = 10 * 1024 * 1024;

    @Bean
    public WebClient rssWebClient() {
        ExchangeStrategies strategies = ExchangeStrategies.builder()
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(MAX_FEED_BYTES))
                .build();
        return WebClient.builder()
                .defaultHeader(HttpHeaders.USER_AGENT, BROWSER_USER_AGENT)
                .exchangeStrategies(strategies)
                .build();
    }

    @Bean
    public List<SourceConnector> rssSourceConnectors(RssConnectorProperties properties, WebClient rssWebClient) {
        return properties.feeds().stream()
                .map(feed -> (SourceConnector) new RssSourceConnector(feed.name(), feed.url(), rssWebClient))
                .toList();
    }
}
