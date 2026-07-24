package com.storysignal.connector.rss;

import com.rometools.rome.feed.synd.SyndContent;
import com.rometools.rome.feed.synd.SyndEnclosure;
import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.rome.io.XmlReader;
import com.storysignal.article.dto.ArticleDTO;
import java.io.ByteArrayInputStream;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Generic {@link SourceConnector} for any RSS 2.0 or Atom feed, parsed with ROME so a single
 * implementation covers every configured source regardless of feed format.
 */
public class RssSourceConnector implements SourceConnector {

    private static final Logger log = LoggerFactory.getLogger(RssSourceConnector.class);
    private static final Duration FETCH_TIMEOUT = Duration.ofSeconds(10);

    private final String name;
    private final String feedUrl;
    private final WebClient webClient;

    public RssSourceConnector(String name, String feedUrl, WebClient webClient) {
        this.name = name;
        this.feedUrl = feedUrl;
        this.webClient = webClient;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public List<ArticleDTO> fetchLatest() {
        long startedAt = System.currentTimeMillis();
        byte[] body = webClient.get()
                .uri(feedUrl)
                .retrieve()
                .bodyToMono(byte[].class)
                .block(FETCH_TIMEOUT);

        SyndFeed feed;
        try {
            feed = new SyndFeedInput().build(new XmlReader(new ByteArrayInputStream(body)));
        } catch (Exception e) {
            throw new RssFeedParseException(name, e);
        }

        List<ArticleDTO> articles = feed.getEntries().stream()
                .map(this::toArticleDto)
                .toList();

        log.info("RSS fetch complete: source={} articles={} durationMs={}",
                name, articles.size(), System.currentTimeMillis() - startedAt);
        return articles;
    }

    private ArticleDTO toArticleDto(SyndEntry entry) {
        String content = entry.getContents().stream()
                .findFirst()
                .map(SyndContent::getValue)
                .orElse(null);
        String summary = Optional.ofNullable(entry.getDescription())
                .map(SyndContent::getValue)
                .orElse(null);
        String imageUrl = entry.getEnclosures().stream()
                .filter(e -> e.getType() != null && e.getType().startsWith("image"))
                .findFirst()
                .map(SyndEnclosure::getUrl)
                .orElse(null);
        Instant publishedAt = Optional.ofNullable(entry.getPublishedDate())
                .or(() -> Optional.ofNullable(entry.getUpdatedDate()))
                .map(java.util.Date::toInstant)
                .orElse(null);

        return new ArticleDTO(entry.getTitle(), content, summary, name, entry.getLink(), imageUrl, publishedAt);
    }
}
