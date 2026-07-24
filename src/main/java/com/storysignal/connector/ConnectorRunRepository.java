package com.storysignal.connector;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConnectorRunRepository extends JpaRepository<ConnectorRun, UUID> {
}
