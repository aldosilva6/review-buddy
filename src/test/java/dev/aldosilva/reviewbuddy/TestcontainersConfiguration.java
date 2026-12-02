package dev.aldosilva.reviewbuddy;

import java.time.Duration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    /** One container shared by every Spring test context, so extra contexts don't each pay Postgres' startup time. */
    private static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer(DockerImageName.parse("postgres:latest")).withStartupTimeout(Duration.ofMinutes(5));

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        POSTGRES.start(); // no-op when already running
        return POSTGRES;
    }
}
