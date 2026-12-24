package io.github.rustijan.personalcalendar;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.servlet.http.Cookie;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * Base class for API tests: the real application, a real PostgreSQL, and
 * helpers to create users. Each helper call makes a new user with a random
 * email, so tests never depend on each other's data.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public abstract class ApiTestSupport {

    protected static final String PASSWORD = "secret-password-1";

    @Autowired
    protected MockMvcTester mvc;

    protected static String randomEmail() {
        return "user-" + UUID.randomUUID() + "@example.ru";
    }

    /**
     * Adds a valid CSRF token the way the browser does: fetch /api/auth/csrf,
     * then send the XSRF-TOKEN cookie back plus the same value in X-XSRF-TOKEN.
     *
     * <p>Spring Security's own {@code csrf()} test helper is deliberately not used:
     * it permanently replaces the token store in the shared test application,
     * which hides the real cookie from every later test.
     */
    protected MockMvcTester.MockMvcRequestBuilder withCsrf(MockMvcTester.MockMvcRequestBuilder request) {
        String token = fetchCsrfToken();
        return request.cookie(new Cookie("XSRF-TOKEN", token)).header("X-XSRF-TOKEN", token);
    }

    protected String fetchCsrfToken() {
        return mvc.get().uri("/api/auth/csrf").exchange().getMvcResult().getResponse()
                .getHeaders("Set-Cookie").stream()
                .filter(header -> header.startsWith("XSRF-TOKEN="))
                .map(header -> header.substring("XSRF-TOKEN=".length(), header.indexOf(';')))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No XSRF-TOKEN cookie was set"));
    }

    protected MvcTestResult register(String email, String password) {
        return withCsrf(mvc.post().uri("/api/auth/register"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "password": "%s"}
                        """.formatted(email, password))
                .exchange();
    }

    protected MvcTestResult login(String email, String password) {
        return withCsrf(mvc.post().uri("/api/auth/login"))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("email", email)
                .param("password", password)
                .exchange();
    }

    /** Registers and logs in a new user; returns the session that keeps them logged in. */
    protected MockHttpSession newLoggedInUser() {
        String email = randomEmail();
        assertThat(register(email, PASSWORD)).hasStatus(201);
        MvcTestResult login = login(email, PASSWORD);
        assertThat(login).hasStatusOk();
        return (MockHttpSession) login.getMvcResult().getRequest().getSession(false);
    }

    /** @param interests topic codes, e.g. "SPORT", "TECH" */
    protected MockHttpSession newUserWithProfile(String birthDate, String... interests) {
        MockHttpSession session = newLoggedInUser();
        saveProfile(session, birthDate, interests);
        return session;
    }

    protected void saveProfile(MockHttpSession session, String birthDate, String... interests) {
        String codes = Arrays.stream(interests).map(code -> "\"" + code + "\"").collect(Collectors.joining(","));
        assertThat(withCsrf(mvc.put().uri("/api/profile")).session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "Анна", "birthDate": "%s", "timeZone": "Europe/Moscow", "interests": [%s]}
                        """.formatted(birthDate, codes)))
                .hasStatusOk();
    }
}
