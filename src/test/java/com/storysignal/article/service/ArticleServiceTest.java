package com.storysignal.article.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.storysignal.article.dto.PendingCountResponse;
import com.storysignal.article.entity.Article;
import com.storysignal.article.repository.ArticleRepository;
import com.storysignal.connector.rss.RssConnectorProperties;
import java.util.List;
import org.junit.jupiter.api.Test;

class ArticleServiceTest {

    @Test
    void pendingCountQueriesPendingArticlesWithinTheFreshnessWindow() {
        ArticleRepository articleRepository = mock(ArticleRepository.class);
        when(articleRepository.countByStatusAndPublishedAtAfter(eq(Article.STATUS_PENDING), any()))
                .thenReturn(42L);
        RssConnectorProperties properties = new RssConnectorProperties(List.of(), 72);
        ArticleService service = new ArticleService(articleRepository, properties);

        PendingCountResponse response = service.pendingCount();

        assertThat(response.count()).isEqualTo(42);
        verify(articleRepository).countByStatusAndPublishedAtAfter(eq(Article.STATUS_PENDING), any());
    }
}
