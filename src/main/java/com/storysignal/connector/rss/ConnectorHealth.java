package com.storysignal.connector.rss;

import com.storysignal.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "connector_health")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ConnectorHealth extends BaseEntity {

    @Column(name = "source_name", nullable = false, unique = true)
    private String sourceName;

    @Column(name = "last_attempt_at", nullable = false)
    private Instant lastAttemptAt;

    @Column(name = "last_success_at")
    private Instant lastSuccessAt;

    @Column(name = "last_failure_at")
    private Instant lastFailureAt;

    @Column(name = "consecutive_failures", nullable = false)
    private int consecutiveFailures;

    @Column(name = "last_error_message", columnDefinition = "text")
    private String lastErrorMessage;

    @Column(name = "last_fetched_count")
    private Integer lastFetchedCount;

    public ConnectorHealth(String sourceName) {
        this.sourceName = sourceName;
    }

    public void recordSuccess(int fetchedCount) {
        Instant now = Instant.now();
        this.lastAttemptAt = now;
        this.lastSuccessAt = now;
        this.consecutiveFailures = 0;
        this.lastErrorMessage = null;
        this.lastFetchedCount = fetchedCount;
    }

    public void recordFailure(String errorMessage) {
        Instant now = Instant.now();
        this.lastAttemptAt = now;
        this.lastFailureAt = now;
        this.consecutiveFailures++;
        this.lastErrorMessage = errorMessage;
    }
}
