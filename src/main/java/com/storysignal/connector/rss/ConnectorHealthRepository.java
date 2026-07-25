package com.storysignal.connector.rss;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConnectorHealthRepository extends JpaRepository<ConnectorHealth, UUID> {

    Optional<ConnectorHealth> findBySourceName(String sourceName);
}
