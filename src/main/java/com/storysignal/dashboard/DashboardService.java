package com.storysignal.dashboard;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class DashboardService {

    private final DashboardRepository dashboardRepository;

    public DashboardService(DashboardRepository dashboardRepository) {
        this.dashboardRepository = dashboardRepository;
    }

    public List<DashboardItem> topArticles(int limit) {
        return dashboardRepository.findRanked().stream()
                .map(DashboardItem::from)
                .limit(limit)
                .toList();
    }
}
