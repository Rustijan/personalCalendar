package io.github.rustijan.personalcalendar.habit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.jayway.jsonpath.JsonPath;
import io.github.rustijan.personalcalendar.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** "Today" in these tests is 15 June 2026 (see TestcontainersConfiguration). */
class HabitIntegrationTest extends ApiTestSupport {

    private static final String TODAY = "2026-06-15";
    private static final String YESTERDAY = "2026-06-14";
    private static final String TOMORROW = "2026-06-16";

    private MockHttpSession anna;

    @BeforeEach
    void createUser() {
        anna = userWithProfile("Europe/Moscow");
    }

    private MockHttpSession userWithProfile(String timeZone) {
        MockHttpSession session = newLoggedInUser();
        assertThat(withCsrf(mvc.put().uri("/api/profile")).session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "Анна", "birthDate": "1990-07-23", "timeZone": "%s", "interests": []}
                        """.formatted(timeZone)))
                .hasStatusOk();
        return session;
    }

    private MvcTestResult create(MockHttpSession session, String json) {
        return withCsrf(mvc.post().uri("/api/habits")).session(session)
                .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private int newHabit(String title, String startDate) {
        MvcTestResult result = create(anna, "{\"title\": \"%s\", \"startDate\": \"%s\"}".formatted(title, startDate));
        assertThat(result).hasStatus(201);
        return JsonPath.read(body(result), "$.id");
    }

    private MvcTestResult mark(MockHttpSession session, int id, String date) {
        return withCsrf(mvc.put().uri("/api/habits/{id}/completions/{date}", id, date)).session(session).exchange();
    }

    private MvcTestResult unmark(MockHttpSession session, int id, String date) {
        return withCsrf(mvc.delete().uri("/api/habits/{id}/completions/{date}", id, date)).session(session).exchange();
    }

    private MvcTestResult archive(MockHttpSession session, int id) {
        return withCsrf(mvc.delete().uri("/api/habits/{id}", id)).session(session).exchange();
    }

    private MvcTestResult rename(MockHttpSession session, int id, String title) {
        return withCsrf(mvc.patch().uri("/api/habits/{id}", id)).session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\": \"%s\"}".formatted(title)).exchange();
    }

    private <T> T onDay(MockHttpSession session, String date, String path) {
        return get(session, "/api/habits?date=" + date, path);
    }

    private <T> T get(MockHttpSession session, String uri, String path) {
        MvcTestResult result = mvc.get().uri(uri).session(session).exchange();
        assertThat(result).hasStatusOk();
        return JsonPath.read(body(result), path);
    }

    private static String body(MvcTestResult result) {
        try {
            return result.getMvcResult().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.UnsupportedEncodingException exception) {
            throw new AssertionError(exception);
        }
    }

    @Test
    void newHabitStartsTodayByDefault() {
        assertThat(create(anna, "{\"title\": \"  Зарядка \"}")).hasStatus(201).bodyJson().satisfies(json -> {
            assertThat(json).extractingPath("$.title").isEqualTo("Зарядка");
            assertThat(json).extractingPath("$.startDate").isEqualTo(TODAY);
            assertThat(json).extractingPath("$.completed").isEqualTo(false);
        });
        assertThat(this.<List<String>>onDay(anna, TODAY, "$[*].title")).containsExactly("Зарядка");
        assertThat(this.<List<String>>onDay(anna, YESTERDAY, "$[*].title")).isEmpty();
    }

    /** Spec F4: a mark belongs to the selected day. */
    @Test
    void eachDayHasItsOwnMarks() {
        int id = newHabit("Зарядка", "2026-06-01");

        assertThat(mark(anna, id, YESTERDAY)).hasStatus(204);

        assertThat(this.<List<Boolean>>onDay(anna, YESTERDAY, "$[*].completed")).containsExactly(true);
        assertThat(this.<List<Boolean>>onDay(anna, TODAY, "$[*].completed")).containsExactly(false);

        assertThat(unmark(anna, id, YESTERDAY)).hasStatus(204);
        assertThat(this.<List<Boolean>>onDay(anna, YESTERDAY, "$[*].completed")).containsExactly(false);
    }

    @Test
    void repeatingARequestChangesNothing() {
        int id = newHabit("Зарядка", TODAY);

        assertThat(mark(anna, id, TODAY)).hasStatus(204);
        assertThat(mark(anna, id, TODAY)).hasStatus(204);
        assertThat(this.<Integer>get(anna, "/api/habits/history?from=" + TODAY + "&to=" + TODAY,
                "$.days[0].completed")).isEqualTo(1);

        assertThat(unmark(anna, id, TODAY)).hasStatus(204);
        assertThat(unmark(anna, id, TODAY)).hasStatus(204);
    }

    @Test
    void futureDaysAndDaysBeforeTheStartCannotBeMarked() {
        int id = newHabit("Зарядка", TODAY);

        assertThat(mark(anna, id, TOMORROW)).hasStatus(400)
                .bodyJson().extractingPath("$.detail").asString().contains("Будущий день");
        assertThat(mark(anna, id, YESTERDAY)).hasStatus(400)
                .bodyJson().extractingPath("$.detail").isEqualTo("В этот день привычки не было.");
    }

    /** At this moment it is 15 June in Moscow but still 14 June in Pago Pago. */
    @Test
    void todayDependsOnTheUsersTimeZone() {
        MockHttpSession samoa = userWithProfile("Pacific/Pago_Pago");
        MvcTestResult created = create(samoa, "{\"title\": \"Зарядка\"}");
        assertThat(created).bodyJson().extractingPath("$.startDate").isEqualTo(YESTERDAY);
        int id = JsonPath.read(body(created), "$.id");

        assertThat(mark(samoa, id, YESTERDAY)).hasStatus(204);
        assertThat(mark(samoa, id, TODAY)).hasStatus(400);
    }

    @Test
    void invalidHabitsAreRejected() {
        assertThat(create(anna, "{\"title\": \"  \"}")).hasStatus(400)
                .bodyJson().extractingPath("$.errors.title").isEqualTo("Введите название привычки.");
        assertThat(create(anna, "{\"title\": \"%s\"}".formatted("a".repeat(101)))).hasStatus(400)
                .bodyJson().extractingPath("$.errors.title").asString().contains("100");
        assertThat(create(anna, "{\"title\": \"Бег\", \"startDate\": \"" + TOMORROW + "\"}")).hasStatus(400)
                .bodyJson().extractingPath("$.errors.startDate").asString().contains("в будущем");
        assertThat(create(anna, "{\"title\": \"Бег\", \"startDate\": \"1990-07-22\"}")).hasStatus(400)
                .bodyJson().extractingPath("$.errors.startDate").asString().contains("рождения");
    }

    @Test
    void renameKeepsMarks() {
        int id = newHabit("Бег", TODAY);
        mark(anna, id, TODAY);

        assertThat(rename(anna, id, "Бег 5 км")).hasStatus(204);

        assertThat(this.<String>onDay(anna, TODAY, "$[0].title")).isEqualTo("Бег 5 км");
        assertThat(this.<Boolean>onDay(anna, TODAY, "$[0].completed")).isTrue();
    }

    @Test
    void deletedHabitDisappearsTodayButStaysInThePast() {
        int id = newHabit("Бег", "2026-06-13");
        mark(anna, id, YESTERDAY);
        mark(anna, id, TODAY);

        assertThat(archive(anna, id)).hasStatus(204);
        assertThat(archive(anna, id)).hasStatus(204);

        assertThat(this.<List<String>>onDay(anna, TODAY, "$[*].title")).isEmpty();
        assertThat(this.<Boolean>onDay(anna, YESTERDAY, "$[0].completed")).isTrue();
        assertThat(this.<Boolean>onDay(anna, YESTERDAY, "$[0].archived")).isTrue();
        assertThat(rename(anna, id, "Другое")).hasStatus(400);

        String history = "/api/habits/history?from=2026-06-13&to=" + TODAY;
        assertThat(this.<List<Integer>>get(anna, history, "$.days[*].completed")).containsExactly(0, 1, 0);
        assertThat(this.<List<Integer>>get(anna, history, "$.days[*].total")).containsExactly(1, 1, 0);
    }

    @Test
    void historySummarizesDaysAndHabits() {
        int exercise = newHabit("Зарядка", "2026-06-13");
        int reading = newHabit("Чтение", YESTERDAY);
        mark(anna, exercise, TODAY);
        mark(anna, exercise, "2026-06-13");
        mark(anna, reading, TODAY);

        String june = "/api/habits/history?from=2026-06-01&to=2026-06-30";
        assertThat(this.<Integer>get(anna, june, "$.days.length()")).isEqualTo(30);
        assertThat(this.<Integer>get(anna, june, "$.days[14].completed")).isEqualTo(2);
        assertThat(this.<Integer>get(anna, june, "$.days[14].total")).isEqualTo(2);
        assertThat(this.<Integer>get(anna, june, "$.days[12].total")).isEqualTo(1);
        // Future days are not counted: 13, 14 and 15 June for the first habit.
        assertThat(this.<List<Integer>>get(anna, june, "$.habits[*].activeDays")).containsExactly(3, 2);
        assertThat(this.<List<String>>get(anna, june, "$.habits[0].completedDates"))
                .containsExactly("2026-06-13", TODAY);
    }

    @Test
    void wrongDatesAreRejected() {
        assertThat(mvc.get().uri("/api/habits?date=2026-02-31").session(anna)).hasStatus(400)
                .bodyJson().extractingPath("$.detail").asString().contains("Проверьте дату");
        assertThat(mvc.get().uri("/api/habits?date=1800-01-01").session(anna)).hasStatus(400);
        assertThat(mvc.get().uri("/api/habits/history?from=2026-06-02&to=2026-06-01").session(anna)).hasStatus(400);
        assertThat(mvc.get().uri("/api/habits/history?from=2024-01-01&to=2026-01-01").session(anna)).hasStatus(400);
    }

    /** Spec F19, for every habit endpoint. */
    @Test
    void anotherUserCannotSeeOrChangeHabits() {
        int id = newHabit("Зарядка", "2026-06-01");
        mark(anna, id, YESTERDAY);
        MockHttpSession boris = userWithProfile("Europe/Moscow");

        assertThat(this.<List<String>>onDay(boris, TODAY, "$[*].title")).isEmpty();
        assertThat(this.<List<String>>get(boris, "/api/habits/history?from=2026-06-01&to=2026-06-30",
                "$.habits[*].title")).isEmpty();
        assertThat(rename(boris, id, "Чужое")).hasStatus(404);
        assertThat(mark(boris, id, TODAY)).hasStatus(404);
        assertThat(unmark(boris, id, YESTERDAY)).hasStatus(404);
        assertThat(archive(boris, id)).hasStatus(404);

        assertThat(this.<String>onDay(anna, TODAY, "$[0].title")).isEqualTo("Зарядка");
        assertThat(this.<Boolean>onDay(anna, TODAY, "$[0].completed")).isFalse();
        assertThat(this.<Boolean>onDay(anna, YESTERDAY, "$[0].completed")).isTrue();
    }

    @Test
    void habitsNeedLoginAndProfile() {
        assertThat(mvc.get().uri("/api/habits?date=" + TODAY)).hasStatus(401);
        assertThat(mvc.get().uri("/api/habits?date=" + TODAY).session(newLoggedInUser())).hasStatus(404);
    }
}
