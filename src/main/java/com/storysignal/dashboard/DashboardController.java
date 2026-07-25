package com.storysignal.dashboard;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@Tag(name = "Dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @Operation(summary = "Today's reel suggestions",
            description = "A handful of covered articles ranked by shouldCover, opportunityScore, publishedAt "
                    + "— the shortlist to pick from, not the full history. Defaults to 5.")
    @GetMapping
    public List<DashboardItem> dashboard(@RequestParam(defaultValue = "5") int limit) {
        return dashboardService.topArticles(limit);
    }
}
