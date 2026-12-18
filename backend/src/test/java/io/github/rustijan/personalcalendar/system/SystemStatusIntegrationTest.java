package io.github.rustijan.personalcalendar.system;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.rustijan.personalcalendar.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/**
 * Starts the whole application against a real PostgreSQL and checks that
 * Flyway ran and the status endpoint reads the database.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SystemStatusIntegrationTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void statusReportsDatabaseAndAppliedMigration() {
        assertThat(mvc.get().uri("/api/system/status"))
                .hasStatusOk()
                .bodyJson()
                .satisfies(json -> {
                    assertThat(json).extractingPath("$.database").asString().startsWith("PostgreSQL 18");
                    assertThat(json).extractingPath("$.schemaVersion").isEqualTo("1");
                    assertThat(json).extractingPath("$.topicCount").isEqualTo(10);
                });
    }

    @Test
    void healthEndpointIsUp() {
        assertThat(mvc.get().uri("/actuator/health"))
                .hasStatus(HttpStatus.OK)
                .bodyJson()
                .extractingPath("$.status").isEqualTo("UP");
    }
}
