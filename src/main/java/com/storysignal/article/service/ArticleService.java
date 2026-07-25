package com.storysignal.article.service;

import com.storysignal.article.dto.ArticleResponse;
import com.storysignal.article.dto.PendingCountResponse;
import com.storysignal.article.entity.Article;
import com.storysignal.article.repository.ArticleRepository;
import com.storysignal.common.exception.ResourceNotFoundException;
import com.storysignal.connector.rss.RssConnectorProperties;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

@Service
public class ArticleService {

    private final ArticleRepository articleRepository;
    private final RssConnectorProperties rssConnectorProperties;

    public ArticleService(ArticleRepository articleRepository, RssConnectorProperties rssConnectorProperties) {
        this.articleRepository = articleRepository;
        this.rssConnectorProperties = rssConnectorProperties;
    }

    public Page<ArticleResponse> list(int page, int size) {
        return articleRepository.findAllByOrderByPublishedAtDesc(PageRequest.of(page, size))
                .map(ArticleResponse::from);
    }

    public ArticleResponse get(UUID id) {
        Article article = articleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Article not found: " + id));
        return ArticleResponse.from(article);
    }

    /**
     * How many not-yet-analyzed articles are still within the ingest freshness window right now
     * — the same count {@code analyze-pending} (regenerate=false) would act on, surfaced without
     * actually triggering any LLM calls, so the UI can show it before you decide to spend on it.
     */
    public PendingCountResponse pendingCount() {
        Instant cutoff = Instant.now().minus(rssConnectorProperties.maxAgeHours(), ChronoUnit.HOURS);
        long count = articleRepository.countByStatusAndPublishedAtAfter(Article.STATUS_PENDING, cutoff);
        return new PendingCountResponse(count);
    }
}
