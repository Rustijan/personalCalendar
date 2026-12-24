package io.github.rustijan.personalcalendar.news;

import static io.github.rustijan.personalcalendar.TestcontainersConfiguration.NOW;
import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import io.github.rustijan.personalcalendar.ApiTestSupport;
import io.github.rustijan.personalcalendar.news.NewsProvider.FetchedArticle;
import io.github.rustijan.personalcalendar.topic.Topic;
import io.github.rustijan.personalcalendar.topic.TopicRepository;
import org.assertj.core.api.AbstractObjectAssert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class NewsIntegrationTest extends ApiTestSupport {

    @Autowired
    private FakeNewsProvider provider;
    @Autowired
    private NewsProperties properties;
    @Autowired
    private NewsStore store;
    @Autowired
    private TopicRepository topics;
    @Autowired
    private JdbcTemplate jdbc;

    private MockHttpSession session;

    @BeforeEach
    void startWithoutNews() {
        jdbc.update("DELETE FROM news_feedback");
        jdbc.update("DELETE FROM news_article");
        jdbc.update("DELETE FROM news_source_status");
        provider.reset();
        session = newUserWithProfile("1990-07-23");
    }

    private static FetchedArticle article(String id, String title, Instant publishedAt) {
        return new FetchedArticle(id, "SPORT", "Спорт", title, "", "https://example.org/" + id, publishedAt);
    }

    private MvcTestResult news() {
        MvcTestResult result = mvc.get().uri("/api/news").session(session).exchange();
        assertThat(result).hasStatusOk();
        return result;
    }

    private AbstractObjectAssert<?, ?> value(MvcTestResult result, String path) {
        return assertThat(result).bodyJson().extractingPath(path);
    }

    /** The clock is frozen, so time passes by moving the saved status back. */
    private void timePasses(Duration time) {
        double seconds = time.toMillis() / 1000.0;
        jdbc.update("""
                UPDATE news_source_status SET
                    last_success_at = last_success_at - make_interval(secs => ?),
                    last_error_at = last_error_at - make_interval(secs => ?)
                """, seconds, seconds);
    }

    @Test
    void showsNewestFirstFromBothSources() {
        provider.answer("a", () -> List.of(article("1", "Старая", NOW.minusSeconds(7200)),
                article("future", "Ещё не вышла", NOW.plusSeconds(3600))));
        provider.answer("b", () -> List.of(article("1", "Новая", NOW.minusSeconds(60))));

        MvcTestResult result = news();

        value(result, "$.articles[*].title").isEqualTo(List.of("Новая", "Старая"));
        value(result, "$.articles[0].sourceName").isEqualTo("Вторая газета");
        value(result, "$.articles[0].url").isEqualTo("https://example.org/1");
        value(result, "$.articles[0].topic.name").isEqualTo("Спорт");
        value(result, "$.updatedAt").isEqualTo(NOW.toString());
        value(result, "$.demo").isEqualTo(false);
    }

    @Test
    void asksSourcesAgainOnlyAfterFifteenMinutes() {
        provider.answer("a", () -> List.of(article("1", "Заголовок", NOW)));
        provider.answer("b", () -> List.of(article("2", "Другой", NOW)));
        news();
        news();
        assertThat(provider.calls).hasValue(2);

        timePasses(Duration.ofMinutes(14));
        news();
        assertThat(provider.calls).hasValue(2);

        timePasses(Duration.ofMinutes(1));
        news();
        assertThat(provider.calls).hasValue(4);
    }

    @Test
    void severalUsersAtOnceCauseOneLoading() {
        provider.answer("a", () -> List.of(article("1", "Заголовок", NOW)));
        provider.answer("b", () -> List.of(article("2", "Другой", NOW)));

        CompletableFuture.allOf(
                CompletableFuture.runAsync(this::news),
                CompletableFuture.runAsync(this::news),
                CompletableFuture.runAsync(this::news)).join();

        assertThat(provider.calls).hasValue(2);
    }

    @Test
    void correctedHeadlineReplacesTheOldOne() {
        provider.answer("a", () -> List.of(article("1", "С опечаткой", NOW)));
        news();
        provider.answer("a", () -> List.of(article("1", "Исправленный", NOW)));
        timePasses(Duration.ofMinutes(15));

        value(news(), "$.articles[*].title").isEqualTo(List.of("Исправленный"));
    }

    /** Spec F15: the failure is named and does not block the other source. */
    @Test
    void oneFailedSourceIsReportedNextToTheNews() {
        provider.answer("b", () -> List.of(article("1", "Работает", NOW)));

        MvcTestResult result = news();

        value(result, "$.articles[*].title").isEqualTo(List.of("Работает"));
        value(result, "$.sources[0].name").isEqualTo("Первая газета");
        value(result, "$.sources[0].error").isEqualTo("Источник выключен в тесте.");
        value(result, "$.sources[1].error").isNull();
    }

    @Test
    void savedNewsRemainsWhenEverythingFailsLater() {
        provider.answer("a", () -> List.of(article("1", "Сохранённая", NOW.minusSeconds(60))));
        provider.answer("b", () -> List.of(article("2", "Тоже", NOW.minusSeconds(90))));
        news();
        timePasses(Duration.ofMinutes(20));
        provider.reset();

        MvcTestResult result = news();

        value(result, "$.articles[*].title").isEqualTo(List.of("Сохранённая", "Тоже"));
        value(result, "$.updatedAt").isEqualTo(NOW.minus(Duration.ofMinutes(20)).toString());
        value(result, "$.sources[*].error").asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST).hasSize(2);
    }

    @Test
    void failedSourceIsRetriedAfterThirtySecondsAndRecovers() {
        value(news(), "$.updatedAt").isNull();
        news();
        assertThat(provider.calls).hasValue(2);

        provider.answer("a", () -> List.of(article("1", "Снова работает", NOW)));
        timePasses(Duration.ofSeconds(30));

        MvcTestResult result = news();
        value(result, "$.articles[*].title").isEqualTo(List.of("Снова работает"));
        value(result, "$.sources[0].error").isNull();
    }

    @Test
    void unexpectedErrorInOneSourceIsAlsoReported() {
        provider.answer("a", () -> {
            throw new IllegalStateException("bug");
        });
        provider.answer("b", () -> List.of(article("1", "Работает", NOW)));

        value(news(), "$.sources[0].error").isEqualTo("Не удалось обработать ответ источника.");
    }

    @Test
    void articlesNotSeenForThirtyDaysAreDeleted() {
        store.saveSuccess("a", List.of(article("old", "Давняя", NOW)), NOW.minus(Duration.ofDays(31)));
        store.saveSuccess("a", List.of(article("new", "Свежая", NOW)), NOW);

        assertThat(jdbc.queryForList("SELECT title FROM news_article", String.class)).containsExactly("Свежая");
        assertThat(jdbc.queryForObject("SELECT last_success_at FROM news_source_status", Timestamp.class))
                .isEqualTo(Timestamp.from(NOW));
    }

    /** A typo in news-sources.yml would otherwise appear only when news is saved. */
    @Test
    void configuredTopicsExist() {
        List<String> known = topics.findAll().stream().map(Topic::getCode).toList();

        assertThat(properties.sources()).hasSize(2)
                .allSatisfy(feed -> assertThat(known).containsAll(feed.topics().keySet()));
        assertThat(properties.sources().getFirst().topicByCategory())
                .containsEntry("Наука и техника", "SCIENCE").containsEntry("Бывший СССР", "WORLD");
    }

    @Test
    void newsNeedsLogin() {
        assertThat(mvc.get().uri("/api/news")).hasStatus(401);
    }
}
