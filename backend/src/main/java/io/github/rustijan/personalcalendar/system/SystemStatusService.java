package io.github.rustijan.personalcalendar.system;

import java.time.Clock;
import java.time.Instant;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Reads three facts straight from the database with plain SQL.
 * There are no JPA entities yet: they arrive with the first feature in phase 2.
 */
@Service
public class SystemStatusService {

    private final JdbcTemplate jdbc;
    private final Clock clock;

    public SystemStatusService(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    public SystemStatus currentStatus() {
        String database = jdbc.queryForObject("SHOW server_version", String.class);
        String schemaVersion = jdbc.queryForObject("""
                SELECT version FROM flyway_schema_history
                WHERE success AND version IS NOT NULL
                ORDER BY installed_rank DESC
                LIMIT 1
                """, String.class);
        Integer topicCount = jdbc.queryForObject("SELECT count(*) FROM topic", Integer.class);
        return new SystemStatus("PostgreSQL " + database, schemaVersion, topicCount, Instant.now(clock));
    }
}
