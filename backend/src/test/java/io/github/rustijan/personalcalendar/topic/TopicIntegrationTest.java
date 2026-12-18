package io.github.rustijan.personalcalendar.topic;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.rustijan.personalcalendar.ApiTestSupport;
import org.junit.jupiter.api.Test;

class TopicIntegrationTest extends ApiTestSupport {

    @Test
    void listsAllTopicsInDisplayOrder() {
        assertThat(mvc.get().uri("/api/topics").session(newLoggedInUser()))
                .hasStatusOk()
                .bodyJson()
                .satisfies(json -> {
                    assertThat(json).extractingPath("$.length()").isEqualTo(10);
                    assertThat(json).extractingPath("$[0].code").isEqualTo("TECH");
                    assertThat(json).extractingPath("$[0].name").isEqualTo("Технологии и медиа");
                    assertThat(json).extractingPath("$[9].code").isEqualTo("AUTO");
                });
    }
}
