package com.storysignal;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Shared Testcontainers Postgres instance for integration tests. The container is started once
 * and reused across all test classes that extend this class (Testcontainers singleton pattern).
 *
 * <p>Deliberately NOT annotated with {@code @Testcontainers}/{@code @Container}: that combination
 * has the JUnit extension stop the (inherited, shared) static field after each test class's last
 * method, which kills the container for every subsequent test class. Lifecycle is managed
 * manually below instead, exactly once for the whole JVM.
 */
public abstract class AbstractIntegrationTest {

    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:16"))
                    .withDatabaseName("storysignal")
                    .withUsername("storysignal")
                    .withPassword("storysignal");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }
}
