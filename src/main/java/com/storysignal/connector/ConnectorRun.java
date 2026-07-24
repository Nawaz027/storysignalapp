package com.storysignal.connector;

import com.storysignal.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "connector_runs")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ConnectorRun extends BaseEntity {

    @Column(name = "connector_type", nullable = false)
    private String connectorType;

    @Column(nullable = false)
    private String status;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "items_fetched")
    private Integer itemsFetched;

    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;

    public ConnectorRun(String connectorType, String status, Instant startedAt, Instant completedAt,
                         Integer itemsFetched, String errorMessage) {
        this.connectorType = connectorType;
        this.status = status;
        this.startedAt = startedAt;
        this.completedAt = completedAt;
        this.itemsFetched = itemsFetched;
        this.errorMessage = errorMessage;
    }
}
