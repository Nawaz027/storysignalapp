package com.storysignal.scheduler;

import com.storysignal.article.dto.RefreshResponse;
import com.storysignal.article.service.ArticleRefreshService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodically ingests new articles so high-volume RSS sources (which only serve a rolling window
 * of their N most recent items) don't churn stories out of their feed before {@code refresh} ever
 * sees them. Deliberately never auto-analyzes — analysis (and its LLM cost) stays a decision you
 * make yourself via "Refresh & Analyze" or "Analyze Pending", never something that runs
 * unattended on a timer.
 */
@Component
@EnableConfigurationProperties(SchedulerProperties.class)
@ConditionalOnProperty(prefix = "scheduler.refresh", name = "enabled", matchIfMissing = true)
public class AutoRefreshScheduler {

    private static final Logger log = LoggerFactory.getLogger(AutoRefreshScheduler.class);

    private final ArticleRefreshService articleRefreshService;

    public AutoRefreshScheduler(ArticleRefreshService articleRefreshService) {
        this.articleRefreshService = articleRefreshService;
    }

    @Scheduled(fixedRateString = "${scheduler.refresh.interval-minutes}", timeUnit = TimeUnit.MINUTES)
    public void autoRefresh() {
        try {
            RefreshResponse response = articleRefreshService.refresh(false);
            log.info("Scheduled auto-refresh complete: fetched={} new={} duplicates={}",
                    response.totalFetched(), response.newArticles(), response.duplicatesSkipped());
        } catch (Exception e) {
            log.error("Scheduled auto-refresh failed, will retry next interval", e);
        }
    }
}
