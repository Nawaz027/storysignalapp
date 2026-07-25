package com.storysignal.analytics;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analytics")
@Tag(name = "Analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final ScoringCalibrationService scoringCalibrationService;

    public AnalyticsController(AnalyticsService analyticsService, ScoringCalibrationService scoringCalibrationService) {
        this.analyticsService = analyticsService;
        this.scoringCalibrationService = scoringCalibrationService;
    }

    @Operation(summary = "Top-performing reels",
            description = "Reels ranked by their latest recorded view count. Requires performance snapshots "
                    + "to have been recorded via POST /reel-packages/{id}/performance first — this is a "
                    + "leaderboard over data you log manually, not an automatic Instagram pull.")
    @GetMapping("/top-performing")
    public List<TopPerformingItem> topPerforming(@RequestParam(defaultValue = "10") int limit) {
        return analyticsService.topPerforming(limit);
    }

    @Operation(summary = "Scoring calibration",
            description = "Is opportunityScore actually predicting real performance? Correlation between "
                    + "the editorial score and recorded views/saves, computed only over reels that have both "
                    + "a successful analysis and at least one performance snapshot. Returns insufficientData=true "
                    + "with no correlation numbers until there's enough logged data (5+) for the number to mean "
                    + "anything — this never auto-tunes scoring, it's a read-only calibration check.")
    @GetMapping("/scoring-calibration")
    public ScoringCalibrationResponse scoringCalibration() {
        return scoringCalibrationService.calibration();
    }
}
