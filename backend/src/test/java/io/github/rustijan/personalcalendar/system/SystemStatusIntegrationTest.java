package io.github.rustijan.personalcalendar.system;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.rustijan.personalcalendar.ApiTestSupport;
import org.junit.jupiter.api.Test;

/** The status check and health endpoint stay open without login. */
class SystemStatusIntegrationTest extends ApiTestSupport {

    @Test
    void statusReportsDatabaseAndLatestMigrationWithoutLogin() {
        assertThat(mvc.get().uri("/api/system/status"))
                .hasStatusOk()
                .bodyJson()
                .satisfies(json -> {
                    assertThat(json).extractingPath("$.database").asString().startsWith("PostgreSQL 18");
                    assertThat(json).extractingPath("$.schemaVersion").isEqualTo("3");
                    assertThat(json).extractingPath("$.topicCount").isEqualTo(10);
                });
    }

    @Test
    void healthEndpointIsUpWithoutLogin() {
        assertThat(mvc.get().uri("/actuator/health"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.status").isEqualTo("UP");
    }
}
