package com.storysignal.article.service;

import com.storysignal.article.dto.ArticleDTO;
import com.storysignal.article.dto.RefreshResponse;
import com.storysignal.article.entity.Article;
import com.storysignal.article.repository.ArticleRepository;
import com.storysignal.connector.rss.RssConnectorProperties;
import com.storysignal.connector.rss.SourceConnector;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Runs every configured {@link SourceConnector}, persisting new articles and skipping duplicates
 * by URL. A single connector failing (bad feed, network error, etc.) never stops the others.
 * Articles older than {@code connectors.rss.max-age-days} are ignored — some feeds (e.g. a blog
 * that posts rarely) serve their entire history, and this MVP only cares about what's fresh
 * enough to turn into today's reel.
 */
@Service
public class ArticleRefreshService {

    private static final Logger log = LoggerFactory.getLogger(ArticleRefreshService.class);

    private final List<SourceConnector> connectors;
    private final ArticleRepository articleRepository;
    private final RssConnectorProperties connectorProperties;

    public ArticleRefreshService(List<SourceConnector> connectors, ArticleRepository articleRepository,
                                  RssConnectorProperties connectorProperties) {
        this.connectors = connectors;
        this.articleRepository = articleRepository;
        this.connectorProperties = connectorProperties;
    }

    public RefreshResponse refresh() {
        Instant cutoff = Instant.now().minus(connectorProperties.maxAgeDays(), ChronoUnit.DAYS);
        int totalFetched = 0;
        int newArticles = 0;
        int duplicatesSkipped = 0;

        for (SourceConnector connector : connectors) {
            long startedAt = System.currentTimeMillis();
            List<ArticleDTO> fetched;
            try {
                fetched = connector.fetchLatest();
            } catch (Exception e) {
                log.error("RSS connector failed, continuing: source={}", connector.getName(), e);
                continue;
            }

            List<ArticleDTO> withinWindow = fetched.stream()
                    .filter(dto -> dto.publishedAt() == null || !dto.publishedAt().isBefore(cutoff))
                    .toList();
            int skippedForAge = fetched.size() - withinWindow.size();

            totalFetched += withinWindow.size();
            for (ArticleDTO dto : withinWindow) {
                if (dto.url() == null || dto.url().isBlank()) {
                    log.warn("Skipping article with no URL: source={} title={}", connector.getName(), dto.title());
                    continue;
                }
                if (articleRepository.findByUrl(dto.url()).isPresent()) {
                    duplicatesSkipped++;
                    continue;
                }
                articleRepository.save(new Article(
                        dto.title(), dto.content(), dto.summary(), dto.source(), dto.url(),
                        dto.imageUrl(), dto.publishedAt()));
                newArticles++;
            }

            log.info("RSS connector run complete: source={} fetched={} skippedForAge={} durationMs={}",
                    connector.getName(), fetched.size(), skippedForAge, System.currentTimeMillis() - startedAt);
        }

        return new RefreshResponse(totalFetched, newArticles, duplicatesSkipped);
    }
}
