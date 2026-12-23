package io.github.rustijan.personalcalendar;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import io.github.rustijan.personalcalendar.news.FakeNewsProvider;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Shared setup for integration tests. Import it into any test that needs the
 * database. Every test class using it shares one application and one container.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    /** "Now" in all integration tests: 15 June 2026, 12:00 in Moscow. */
    public static final Instant NOW = Instant.parse("2026-06-15T09:00:00Z");

    /**
     * A throwaway PostgreSQL 18 in Docker, the same version as docker-compose.yml.
     * {@code @ServiceConnection} points Spring's datasource at it.
     */
    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer(DockerImageName.parse("postgres:18-alpine"));
    }

    /** A frozen clock, so ages and "today" do not depend on when tests run. */
    @Bean
    @Primary
    Clock testClock() {
        return Clock.fixed(NOW, ZoneOffset.UTC);
    }

    /** No test may call real news sites. */
    @Bean
    @Primary
    FakeNewsProvider fakeNewsProvider() {
        return new FakeNewsProvider();
    }
}
