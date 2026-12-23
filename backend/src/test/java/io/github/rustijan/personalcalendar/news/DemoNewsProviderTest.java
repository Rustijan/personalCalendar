package io.github.rustijan.personalcalendar.news;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class DemoNewsProviderTest {

    @Test
    void savedHeadlinesAreCompleteAndMarkedAsDemo() throws IOException {
        DemoNewsProvider provider = new DemoNewsProvider(JsonMapper.builder().build());

        assertThat(provider.isDemo()).isTrue();
        assertThat(provider.sources()).hasSize(2).allSatisfy(source -> {
            assertThat(source.code()).startsWith("demo-");
            assertThat(provider.fetch(source)).isNotEmpty().allSatisfy(article -> {
                assertThat(article.title()).isNotBlank();
                assertThat(article.publishedAt()).isNotNull();
                assertThat(FeedParser.isSafeLink(article.url())).isTrue();
            });
        });
    }
}
