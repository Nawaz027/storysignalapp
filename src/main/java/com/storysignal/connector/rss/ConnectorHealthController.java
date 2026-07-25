package com.storysignal.connector.rss;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/connectors")
@Tag(name = "Connectors")
public class ConnectorHealthController {

    private final ConnectorHealthService connectorHealthService;

    public ConnectorHealthController(ConnectorHealthService connectorHealthService) {
        this.connectorHealthService = connectorHealthService;
    }

    @Operation(summary = "RSS source health",
            description = "Per-source status derived from consecutive failures: HEALTHY (0), DEGRADED (1-2), "
                    + "DOWN (3+). Updated on every refresh. Catches a dying/blocked feed early instead of it "
                    + "silently degrading unnoticed.")
    @GetMapping("/health")
    public List<ConnectorHealthResponse> health() {
        return connectorHealthService.getAll();
    }
}
