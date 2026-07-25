package com.storysignal.connector.rss;

import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ConnectorHealthService {

    private final ConnectorHealthRepository connectorHealthRepository;

    public ConnectorHealthService(ConnectorHealthRepository connectorHealthRepository) {
        this.connectorHealthRepository = connectorHealthRepository;
    }

    public void recordSuccess(String sourceName, int fetchedCount) {
        ConnectorHealth health = findOrCreate(sourceName);
        health.recordSuccess(fetchedCount);
        connectorHealthRepository.save(health);
    }

    public void recordFailure(String sourceName, String errorMessage) {
        ConnectorHealth health = findOrCreate(sourceName);
        health.recordFailure(errorMessage);
        connectorHealthRepository.save(health);
    }

    public List<ConnectorHealthResponse> getAll() {
        return connectorHealthRepository.findAll().stream()
                .sorted(Comparator.comparing(ConnectorHealth::getSourceName))
                .map(ConnectorHealthResponse::from)
                .toList();
    }

    private ConnectorHealth findOrCreate(String sourceName) {
        return connectorHealthRepository.findBySourceName(sourceName)
                .orElseGet(() -> new ConnectorHealth(sourceName));
    }
}
