package com.storysignal.dashboard;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@Tag(name = "Dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @Operation(summary = "Ranked dashboard",
            description = "Top analyzed articles ranked by shouldMakeVideo, viralScore, consumerScore, publishedAt.")
    @GetMapping
    public List<DashboardItem> dashboard() {
        return dashboardService.topArticles();
    }
}
