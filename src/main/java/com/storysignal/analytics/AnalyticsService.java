package com.storysignal.analytics;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class AnalyticsService {

    private final AnalyticsRepository analyticsRepository;

    public AnalyticsService(AnalyticsRepository analyticsRepository) {
        this.analyticsRepository = analyticsRepository;
    }

    public List<TopPerformingItem> topPerforming(int limit) {
        return analyticsRepository.findTopPerforming().stream()
                .map(TopPerformingItem::from)
                .limit(limit)
                .toList();
    }
}
