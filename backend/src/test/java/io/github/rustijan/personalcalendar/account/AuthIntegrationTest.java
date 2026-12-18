package io.github.rustijan.personalcalendar.account;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.rustijan.personalcalendar.ApiTestSupport;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class AuthIntegrationTest extends ApiTestSupport {

    @Test
    void registerLoginMeLogout() {
        String email = randomEmail();

        assertThat(register(email, PASSWORD)).hasStatus(201)
                .bodyJson().extractingPath("$.email").isEqualTo(email);

        MvcTestResult login = login(email, PASSWORD);
        assertThat(login).hasStatusOk().bodyJson().extractingPath("$.email").isEqualTo(email);
        MockHttpSession session = (MockHttpSession) login.getMvcResult().getRequest().getSession(false);

        assertThat(mvc.get().uri("/api/auth/me").session(session))
                .hasStatusOk().bodyJson().extractingPath("$.email").isEqualTo(email);

        assertThat(withCsrf(mvc.post().uri("/api/auth/logout")).session(session)).hasStatus(204);

        assertThat(mvc.get().uri("/api/auth/me").session(session)).hasStatus(401);
    }

    @Test
    void emailIsCaseInsensitiveAndUnique() {
        String email = randomEmail();
        assertThat(register(email, PASSWORD)).hasStatus(201);

        assertThat(register(email.toUpperCase(), PASSWORD)).hasStatus(409)
                .bodyJson().extractingPath("$.errors.email").asString().contains("уже зарегистрирован");

        // Login also works with a differently written email.
        assertThat(login("  " + email.toUpperCase() + " ", PASSWORD)).hasStatusOk();
    }

    @Test
    void registrationReportsEveryInvalidField() {
        assertThat(register("not-an-email", "short")).hasStatus(400)
                .bodyJson()
                .satisfies(json -> {
                    assertThat(json).extractingPath("$.errors.email").asString().contains("формате");
                    assertThat(json).extractingPath("$.errors.password").asString().contains("8 символов");
                });
    }

    @Test
    void passwordLongerThanBcryptLimitIsRejected() {
        String tooLong = "a".repeat(73);
        assertThat(register(randomEmail(), tooLong)).hasStatus(400)
                .bodyJson().extractingPath("$.errors.password").asString().contains("слишком длинный");
    }

    @Test
    void wrongPasswordGivesOneGeneralMessage() {
        String email = randomEmail();
        register(email, PASSWORD);

        assertThat(login(email, "wrong-password")).hasStatus(401)
                .bodyJson().extractingPath("$.detail").isEqualTo("Неверный email или пароль.");
        // An unknown email gets exactly the same answer, so emails cannot be guessed.
        assertThat(login(randomEmail(), PASSWORD)).hasStatus(401)
                .bodyJson().extractingPath("$.detail").isEqualTo("Неверный email или пароль.");
    }

    @Test
    void protectedEndpointsNeedLogin() {
        assertThat(mvc.get().uri("/api/auth/me")).hasStatus(401)
                .bodyJson().extractingPath("$.detail").isEqualTo("Войдите в аккаунт.");
        assertThat(mvc.get().uri("/api/profile")).hasStatus(401);
        assertThat(mvc.get().uri("/api/topics")).hasStatus(401);
    }

    @Test
    void changingRequestWithoutCsrfTokenIsRefused() {
        assertThat(mvc.post().uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"%s\", \"password\": \"%s\"}".formatted(randomEmail(), PASSWORD)))
                .hasStatus(403)
                .bodyJson().extractingPath("$.detail").isEqualTo("Сессия устарела. Обновите страницу.");
    }

    /** The real browser flow, without test shortcuts: cookie from /csrf, sent back as a header. */
    @Test
    void csrfTokenFromCookieIsAccepted() {
        MvcTestResult csrfResult = mvc.get().uri("/api/auth/csrf").exchange();
        // Spring Security writes the cookie as a raw Set-Cookie header, as a browser receives it.
        String setCookie = csrfResult.getMvcResult().getResponse().getHeaders("Set-Cookie").stream()
                .filter(header -> header.startsWith("XSRF-TOKEN="))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No XSRF-TOKEN cookie was set"));
        assertThat(setCookie).as("JavaScript must be able to read it").doesNotContainIgnoringCase("HttpOnly");
        String token = setCookie.substring("XSRF-TOKEN=".length(), setCookie.indexOf(';'));

        assertThat(mvc.post().uri("/api/auth/register")
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"%s\", \"password\": \"%s\"}".formatted(randomEmail(), PASSWORD)))
                .hasStatus(201);
    }

    /*
     * Session id rotation at login (protection against session fixation) is
     * Spring Security's default. MockMvc's fake session never changes its id,
     * so this was checked against the running application with curl instead
     * (docs/PHASE_2.md, "How it was checked").
     */

    @Test
    void logoutEndsTheSessionForGood() {
        MockHttpSession session = newLoggedInUser();
        assertThat(withCsrf(mvc.post().uri("/api/auth/logout")).session(session)).hasStatus(204);

        assertThat(session.isInvalid()).isTrue();
        assertThat(mvc.get().uri("/api/profile").session(session)).hasStatus(401);
    }

    @Test
    void logoutNeedsCsrfTokenSoOtherSitesCannotLogUsersOut() {
        MockHttpSession session = newLoggedInUser();
        assertThat(mvc.post().uri("/api/auth/logout").session(session)).hasStatus(403);
        assertThat(mvc.get().uri("/api/auth/me").session(session)).hasStatusOk();
    }
}
