package com.storysignal.generation.controller;

import com.storysignal.generation.dto.PerformanceRequest;
import com.storysignal.generation.dto.PerformanceResponse;
import com.storysignal.generation.service.ReelPerformanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reel-packages/{id}/performance")
@Tag(name = "Performance")
public class ReelPerformanceController {

    private final ReelPerformanceService reelPerformanceService;

    public ReelPerformanceController(ReelPerformanceService reelPerformanceService) {
        this.reelPerformanceService = reelPerformanceService;
    }

    @Operation(summary = "Record a performance snapshot",
            description = "Manually log how a posted reel is doing (views/likes/comments/saves/shares). "
                    + "There's no automatic pull from Instagram — this is a manual check-in, and each call "
                    + "adds a new snapshot rather than overwriting the last one, so you can log a 1-hour and "
                    + "a 24-hour reading separately.")
    @PostMapping
    public PerformanceResponse record(@PathVariable UUID id, @RequestBody PerformanceRequest request) {
        return reelPerformanceService.record(id, request);
    }

    @Operation(summary = "Performance history", description = "All recorded snapshots for this reel, newest first.")
    @GetMapping
    public List<PerformanceResponse> history(@PathVariable UUID id) {
        return reelPerformanceService.history(id);
    }
}
