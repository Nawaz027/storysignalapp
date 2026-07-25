package com.storysignal.connector.rss;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "connectors.rss")
public record RssConnectorProperties(List<Feed> feeds, Integer maxAgeHours) {

    public record Feed(String name, String url) {
    }
}
