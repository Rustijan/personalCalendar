package io.github.rustijan.personalcalendar.system;

import java.time.Instant;

/**
 * What GET /api/system/status returns. It proves the whole chain works:
 * the browser reached Spring Boot, and Spring Boot read PostgreSQL.
 *
 * @param database         PostgreSQL version, read from the database itself
 * @param schemaVersion    the latest Flyway migration applied, e.g. "1"
 * @param topicCount       rows in the topic table, filled by that migration
 * @param serverTime       when the backend answered
 */
public record SystemStatus(String database, String schemaVersion, int topicCount, Instant serverTime) {
}
