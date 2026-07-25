package com.storysignal.scheduler;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.storysignal.article.dto.RefreshResponse;
import com.storysignal.article.service.ArticleRefreshService;
import org.junit.jupiter.api.Test;

class AutoRefreshSchedulerTest {

    @Test
    void autoRefreshCallsRefreshIngestOnlyNeverAnalyze() {
        ArticleRefreshService articleRefreshService = mock(ArticleRefreshService.class);
        when(articleRefreshService.refresh(false)).thenReturn(new RefreshResponse(10, 3, 7, 0, 0));

        AutoRefreshScheduler scheduler = new AutoRefreshScheduler(articleRefreshService);
        scheduler.autoRefresh();

        verify(articleRefreshService).refresh(eq(false));
    }

    @Test
    void autoRefreshSwallowsExceptionsSoFutureRunsAreNotAffected() {
        ArticleRefreshService articleRefreshService = mock(ArticleRefreshService.class);
        when(articleRefreshService.refresh(false)).thenThrow(new RuntimeException("boom"));

        AutoRefreshScheduler scheduler = new AutoRefreshScheduler(articleRefreshService);

        scheduler.autoRefresh(); // must not throw
    }
}
