package io.github.rustijan.personalcalendar.profile;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.rustijan.personalcalendar.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** "Today" in these tests is 15 June 2026 (see TestcontainersConfiguration). */
class ProfileIntegrationTest extends ApiTestSupport {

    private MvcTestResult saveProfile(MockHttpSession session, String json) {
        return withCsrf(mvc.put().uri("/api/profile"))
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)
                .exchange();
    }

    private static String profileJson(String name, String birthDate, String timeZone, String interests) {
        return """
                {"name": "%s", "birthDate": "%s", "timeZone": "%s", "interests": [%s]}
                """.formatted(name, birthDate, timeZone, interests);
    }

    @Test
    void newUserHasNoProfileYet() {
        assertThat(mvc.get().uri("/api/profile").session(newLoggedInUser())).hasStatus(404)
                .bodyJson().extractingPath("$.detail").isEqualTo("Профиль ещё не заполнен.");
    }

    @Test
    void savedProfileHasCalculatedAgeAndZodiacAndSurvivesReload() {
        MockHttpSession session = newLoggedInUser();

        assertThat(saveProfile(session, profileJson(" Анна ", "1990-07-23", "Europe/Moscow", "\"SPORT\", \"TECH\"")))
                .hasStatusOk()
                .bodyJson()
                .satisfies(json -> {
                    assertThat(json).extractingPath("$.name").isEqualTo("Анна");
                    // Birthday on 23 July has not come yet on 15 June 2026.
                    assertThat(json).extractingPath("$.age").isEqualTo(35);
                    assertThat(json).extractingPath("$.zodiac.code").isEqualTo("LEO");
                    assertThat(json).extractingPath("$.zodiac.name").isEqualTo("Лев");
                    // Sorted by the topics' display order, not by the order sent.
                    assertThat(json).extractingPath("$.interests").isEqualTo(java.util.List.of("TECH", "SPORT"));
                });

        // A new request (like a page reload) reads the same data from the database.
        assertThat(mvc.get().uri("/api/profile").session(session)).hasStatusOk()
                .bodyJson().extractingPath("$.zodiac.code").isEqualTo("LEO");
    }

    @Test
    void updateReplacesInterests() {
        MockHttpSession session = newLoggedInUser();
        saveProfile(session, profileJson("Анна", "1990-07-23", "Europe/Moscow", "\"SPORT\", \"TECH\""));

        assertThat(saveProfile(session, profileJson("Анна", "1990-07-23", "Europe/Moscow", "\"CULTURE\"")))
                .hasStatusOk().bodyJson().extractingPath("$.interests").isEqualTo(java.util.List.of("CULTURE"));

        assertThat(saveProfile(session, profileJson("Анна", "1990-07-23", "Europe/Moscow", "")))
                .hasStatusOk().bodyJson().extractingPath("$.interests").isEqualTo(java.util.List.of());
    }

    @Test
    void birthDateInTheFutureIsRejected() {
        assertThat(saveProfile(newLoggedInUser(), profileJson("Анна", "2026-06-16", "Europe/Moscow", "")))
                .hasStatus(400)
                .bodyJson().extractingPath("$.errors.birthDate").isEqualTo("Дата рождения не может быть в будущем.");
    }

    @Test
    void birthDateMoreThan120YearsAgoIsRejected() {
        assertThat(saveProfile(newLoggedInUser(), profileJson("Анна", "1906-06-14", "Europe/Moscow", "")))
                .hasStatus(400)
                .bodyJson().extractingPath("$.errors.birthDate").asString().contains("120 лет");
    }

    @Test
    void impossibleDateIsRejected() {
        assertThat(saveProfile(newLoggedInUser(), profileJson("Анна", "2000-02-31", "Europe/Moscow", "")))
                .hasStatus(400)
                .bodyJson().extractingPath("$.detail").asString().contains("формат");
    }

    @Test
    void blankNameUnknownTopicAndUnknownTimeZoneAreRejected() {
        MockHttpSession session = newLoggedInUser();

        assertThat(saveProfile(session, profileJson("  ", "1990-07-23", "Europe/Moscow", "")))
                .hasStatus(400).bodyJson().extractingPath("$.errors.name").isEqualTo("Введите имя.");
        assertThat(saveProfile(session, profileJson("Анна", "1990-07-23", "Europe/Moscow", "\"COOKING\"")))
                .hasStatus(400).bodyJson().extractingPath("$.errors.interests").isEqualTo("Выбрана неизвестная тема.");
        assertThat(saveProfile(session, profileJson("Анна", "1990-07-23", "Mars/Olympus", "")))
                .hasStatus(400).bodyJson().extractingPath("$.errors.timeZone").isEqualTo("Неизвестный часовой пояс.");
    }

    /** Spec F19: one user never sees or changes another user's data. */
    @Test
    void usersDoNotSeeEachOthersProfiles() {
        MockHttpSession anna = newLoggedInUser();
        MockHttpSession boris = newLoggedInUser();
        saveProfile(anna, profileJson("Анна", "1990-07-23", "Europe/Moscow", "\"SPORT\""));

        assertThat(mvc.get().uri("/api/profile").session(boris)).hasStatus(404);

        saveProfile(boris, profileJson("Борис", "1985-01-10", "Asia/Bishkek", ""));
        assertThat(mvc.get().uri("/api/profile").session(anna)).hasStatusOk()
                .bodyJson().extractingPath("$.name").isEqualTo("Анна");
        assertThat(mvc.get().uri("/api/profile").session(boris)).hasStatusOk()
                .bodyJson().extractingPath("$.name").isEqualTo("Борис");
    }
}
