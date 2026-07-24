package com.storysignal.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Health")
public class HealthController {

    private final String version;

    public HealthController(@Value("${application.version}") String version) {
        this.version = version;
    }

    @Operation(summary = "Service health", description = "Returns service status, version, and current timestamp.")
    @GetMapping("/health")
    public HealthResponse health() {
        return new HealthResponse("UP", version, Instant.now());
    }
}
