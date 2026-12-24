package io.github.rustijan.personalcalendar.personalization;

import static io.github.rustijan.personalcalendar.TestcontainersConfiguration.NOW;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

import com.jayway.jsonpath.JsonPath;
import io.github.rustijan.personalcalendar.ApiTestSupport;
import io.github.rustijan.personalcalendar.news.NewsProvider.FetchedArticle;
import io.github.rustijan.personalcalendar.news.NewsStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Marks → weights → order, through the real API and database. */
class PersonalizationIntegrationTest extends ApiTestSupport {

    private static final String ADULT = "1990-07-23";

    @Autowired
    private NewsStore store;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void startWithoutNews() {
        jdbc.update("DELETE FROM news_feedback");
        jdbc.update("DELETE FROM news_article");
        jdbc.update("DELETE FROM news_source_status");
    }

    /** Saved directly, and both sources are marked as just loaded, so nothing is fetched. */
    private void save(FetchedArticle... articles) {
        store.saveSuccess("a", List.of(articles), NOW);
        store.saveSuccess("b", List.of(), NOW);
    }

    private static FetchedArticle article(String title, String topic, String category, Duration age) {
        return new FetchedArticle(title, topic, category, title, "", "https://example.org/", NOW.minus(age));
    }

    private static FetchedArticle article(String title, String topic, int daysOld) {
        return article(title, topic, "Рубрика", Duration.ofDays(daysOld));
    }

    private long id(String title) {
        return jdbc.queryForObject("SELECT id FROM news_article WHERE title = ?", Long.class, title);
    }

    private <T> T get(MockHttpSession session, String uri, String path) {
        MvcTestResult result = mvc.get().uri(uri).session(session).exchange();
        assertThat(result).hasStatusOk();
        return read(result, path);
    }

    private static <T> T read(MvcTestResult result, String path) {
        return JsonPath.read(new String(result.getMvcResult().getResponse().getContentAsByteArray(),
                StandardCharsets.UTF_8), path);
    }

    private List<String> order(MockHttpSession session) {
        return get(session, "/api/news", "$.articles[*].title");
    }

    private MvcTestResult mark(MockHttpSession session, long id, String value) {
        return withCsrf(mvc.put().uri("/api/news/{id}/feedback", id)).session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"value\": \"%s\"}".formatted(value)).exchange();
    }

    private MvcTestResult unmark(MockHttpSession session, long id) {
        return withCsrf(mvc.delete().uri("/api/news/{id}/feedback", id)).session(session).exchange();
    }

    private void saveExample() {
        save(article("Техника", "TECH", 1), article("Наука", "SCIENCE", 2), article("Бизнес", "BUSINESS", 0),
                article("Другая техника", "TECH", 3));
    }

    /** Spec F10, F13: the order follows the interests and is explained. */
    @Test
    void interestsDecideTheOrderAndTheScoreIsExplained() {
        saveExample();
        MockHttpSession anna = newUserWithProfile(ADULT, "TECH", "SCIENCE");

        assertThat(order(anna)).containsExactly("Техника", "Наука", "Другая техника", "Бизнес");
        assertThat(this.<Integer>get(anna, "/api/news", "$.articles[0].score")).isEqualTo(53);
        assertThat(this.<Object>get(anna, "/api/news", "$.articles[0].signals")).hasToString(
                "{interest=40, topicWeight=0, freshness=13, feedback=0, ageRule=0}");

        saveProfile(anna, ADULT, "BUSINESS");
        assertThat(order(anna)).containsExactly("Бизнес", "Техника", "Наука", "Другая техника");
    }

    /** Spec F11, F12, and the example table of section 10. */
    @Test
    void aMarkChangesWeightAndOrderAndResetBringsThemBack() {
        saveExample();
        MockHttpSession anna = newUserWithProfile(ADULT, "TECH", "SCIENCE");

        MvcTestResult result = mark(anna, id("Другая техника"), "DISLIKE");

        assertThat(result).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                {"topic": {"code": "TECH"}, "weightBefore": 0, "weightAfter": -15}
                """);
        assertThat(order(anna)).containsExactly("Наука", "Техника", "Бизнес", "Другая техника");
        assertThat(this.<String>get(anna, "/api/news", "$.articles[3].feedback")).isEqualTo("DISLIKE");
        assertThat(this.<Integer>get(anna, "/api/personalization", "$.topics[0].weight")).isEqualTo(-15);
        assertThat(this.<Integer>get(anna, "/api/personalization", "$.dislikes")).isEqualTo(1);

        assertThat(withCsrf(mvc.delete().uri("/api/personalization")).session(anna)).hasStatus(204);

        assertThat(order(anna)).containsExactly("Техника", "Наука", "Другая техника", "Бизнес");
        assertThat(this.<List<Object>>get(anna, "/api/personalization", "$.topics")).isEmpty();
        assertThat(this.<List<String>>get(anna, "/api/personalization", "$.interests[*].code"))
                .containsExactly("TECH", "SCIENCE");
    }

    @Test
    void repeatingReplacingAndRemovingAMarkNeverAddsUp() {
        saveExample();
        MockHttpSession anna = newUserWithProfile(ADULT);
        long id = id("Техника");

        assertThat(PersonalizationIntegrationTest.<Integer>read(mark(anna, id, "LIKE"), "$.weightAfter")).isEqualTo(10);
        assertThat(PersonalizationIntegrationTest.<Integer>read(mark(anna, id, "LIKE"), "$.weightAfter")).isEqualTo(10);
        assertThat(PersonalizationIntegrationTest.<Integer>read(mark(anna, id, "DISLIKE"), "$.weightAfter")).isEqualTo(-15);
        MvcTestResult removed = unmark(anna, id);
        assertThat(PersonalizationIntegrationTest.<Integer>read(removed, "$.weightBefore")).isEqualTo(-15);
        assertThat(PersonalizationIntegrationTest.<Integer>read(removed, "$.weightAfter")).isZero();
        assertThat(unmark(anna, id)).hasStatusOk();
    }

    /** Without the lock on the profile, some of these marks would be missing from the weight. */
    @Test
    void simultaneousMarksAreAllCounted() {
        save(IntStream.range(0, 5).mapToObj(i -> article("Спорт " + i, "SPORT", 0)).toArray(FetchedArticle[]::new));
        MockHttpSession anna = newUserWithProfile(ADULT);
        List<CompletableFuture<Void>> clicks = new ArrayList<>();
        // 5 marks: 3 likes and 2 dislikes = 0; any lost mark gives another number.
        for (int i = 0; i < 5; i++) {
            long id = id("Спорт " + i);
            String value = i < 3 ? "LIKE" : "DISLIKE";
            clicks.add(CompletableFuture.runAsync(() -> assertThat(mark(anna, id, value)).hasStatusOk()));
        }
        CompletableFuture.allOf(clicks.toArray(CompletableFuture[]::new)).join();

        assertThat(this.<Integer>get(anna, "/api/personalization", "$.topics[0].weight")).isZero();
        assertThat(this.<Integer>get(anna, "/api/personalization", "$.likes")).isEqualTo(3);
        assertThat(this.<Integer>get(anna, "/api/personalization", "$.dislikes")).isEqualTo(2);
    }

    @Test
    void changingInterestsKeepsLearnedWeights() {
        saveExample();
        MockHttpSession anna = newUserWithProfile(ADULT, "TECH");
        mark(anna, id("Техника"), "LIKE");

        saveProfile(anna, ADULT, "SPORT");

        assertThat(this.<Integer>get(anna, "/api/personalization", "$.topics[0].weight")).isEqualTo(10);
    }

    /** Spec F19: marks of one user are invisible to another and do not affect their news. */
    @Test
    void usersDoNotAffectEachOther() {
        saveExample();
        MockHttpSession anna = newUserWithProfile(ADULT);
        MockHttpSession boris = newUserWithProfile(ADULT);
        List<String> before = order(boris);
        mark(anna, id("Бизнес"), "DISLIKE");

        assertThat(order(boris)).isEqualTo(before);
        assertThat(this.<Integer>get(boris, "/api/personalization", "$.dislikes")).isZero();

        // Boris's reset and removal touch only his own data.
        unmark(boris, id("Бизнес"));
        assertThat(withCsrf(mvc.delete().uri("/api/personalization")).session(boris)).hasStatus(204);
        assertThat(this.<Integer>get(anna, "/api/personalization", "$.dislikes")).isEqualTo(1);
    }

    /** "Now" is 15 June 2026: the first user turns 18 today, the second one tomorrow. */
    @Test
    void harshNewsIsLowerUntilTheEighteenthBirthday() {
        save(article("Происшествие", "SOCIETY", "Происшествия", Duration.ZERO),
                article("Город", "SOCIETY", "Россия", Duration.ofDays(1)));

        assertThat(order(newUserWithProfile("2008-06-15"))).containsExactly("Происшествие", "Город");
        assertThat(order(newUserWithProfile("2008-06-16"))).containsExactly("Город", "Происшествие");
    }

    @Test
    void equalScoresShowTheNewerArticleFirst() {
        save(article("Раньше", "SPORT", "Спорт", Duration.ofMinutes(9)),
                article("Позже", "SPORT", "Спорт", Duration.ofMinutes(5)));

        assertThat(order(newUserWithProfile(ADULT))).containsExactly("Позже", "Раньше");
    }

    /** Twenty per topic: a flood of world news must not push out the only car article. */
    @Test
    void everyTopicStaysInTheList() {
        List<FetchedArticle> many = new ArrayList<>();
        for (int i = 0; i < 70; i++) {
            many.add(article("Мир " + i, "WORLD", "Мир", Duration.ofMinutes(i)));
        }
        many.add(article("Авто", "AUTO", 5));
        save(many.toArray(FetchedArticle[]::new));

        assertThat(order(newUserWithProfile(ADULT, "WORLD"))).hasSize(21)
                .startsWith("Мир 0").contains("Мир 19").endsWith("Авто");
    }

    @Test
    void oldMarkedArticlesAreNotDeleted() {
        store.saveSuccess("a", List.of(article("С отметкой", "SPORT", 40), article("Без отметки", "SPORT", 40)),
                NOW.minus(Duration.ofDays(31)));
        MockHttpSession anna = newUserWithProfile(ADULT);
        mark(anna, id("С отметкой"), "LIKE");

        save(article("Новая", "TECH", 0));

        assertThat(jdbc.queryForList("SELECT title FROM news_article", String.class))
                .containsExactlyInAnyOrder("С отметкой", "Новая");
        assertThat(this.<Integer>get(anna, "/api/personalization", "$.topics[0].weight")).isEqualTo(10);
    }

    @Test
    void wrongRequestsAreRejected() {
        saveExample();
        MockHttpSession anna = newUserWithProfile(ADULT);

        assertThat(mark(anna, -1, "LIKE")).hasStatus(404)
                .bodyJson().extractingPath("$.detail").isEqualTo("Новость не найдена.");
        assertThat(unmark(anna, -1)).hasStatus(404);
        assertThat(mark(anna, id("Техника"), "MAYBE")).hasStatus(400);
        assertThat(withCsrf(mvc.put().uri("/api/news/{id}/feedback", id("Техника"))).session(anna)
                .contentType(MediaType.APPLICATION_JSON).content("{}")).hasStatus(400);
        assertThat(mvc.get().uri("/api/news").session(newLoggedInUser())).hasStatus(404);
    }

    @Test
    void loginAndCsrfTokenAreRequired() {
        assertThat(mvc.get().uri("/api/personalization")).hasStatus(401);
        assertThat(withCsrf(mvc.delete().uri("/api/personalization"))).hasStatus(401);
        assertThat(withCsrf(mvc.delete().uri("/api/news/1/feedback"))).hasStatus(401);
        assertThat(mvc.delete().uri("/api/personalization").session(newLoggedInUser())).hasStatus(403);
    }
}
