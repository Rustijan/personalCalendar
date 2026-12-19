package io.github.rustijan.personalcalendar.common.config;

import java.io.IOException;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import tools.jackson.databind.ObjectMapper;

import io.github.rustijan.personalcalendar.account.AccountPrincipal;
import io.github.rustijan.personalcalendar.account.AuthController.AccountResponse;

/**
 * Who may call what, and how login works.
 *
 * <ul>
 *   <li><b>Session:</b> after login the server keeps the user in an HTTP session;
 *       the browser holds only the session cookie (HttpOnly, so JavaScript cannot read it).</li>
 *   <li><b>Login:</b> Spring Security's standard form login at POST /api/auth/login,
 *       answering with JSON instead of redirects. It also changes the session id
 *       at login, which blocks session-fixation attacks.</li>
 *   <li><b>CSRF:</b> every changing request must send the token from the XSRF-TOKEN
 *       cookie in the X-XSRF-TOKEN header. Another website can make the browser send
 *       our cookie, but cannot read it, so it cannot forge the header.</li>
 * </ul>
 */
@Configuration
public class SecurityConfig {

    private final ObjectMapper json;

    public SecurityConfig(ObjectMapper json) {
        this.json = json;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/auth/register",
                                "/api/auth/login",
                                "/api/auth/csrf"
                        ).permitAll()
                        
                        .requestMatchers(
                                "/api/system/status",
                                "/actuator/health"
                        ).permitAll()
                        
                        .anyRequest().authenticated())
                // Token in a cookie the frontend can read, as recommended for single-page apps.
                .csrf(csrf -> csrf.spa())
                .formLogin(form -> form
                        // Setting loginPage turns off Spring's built-in HTML login page.
                        .loginPage("/api/auth/login")
                        .loginProcessingUrl("/api/auth/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .successHandler((request, response, authentication) ->
                                writeAccount(response, authentication))
                        .failureHandler((request, response, exception) ->
                                writeProblem(response, HttpStatus.UNAUTHORIZED, "Неверный email или пароль.")))
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                .exceptionHandling(errors -> errors
                        // Not logged in: 401 JSON instead of a redirect to a login page.
                        .authenticationEntryPoint((request, response, exception) ->
                                writeProblem(response, HttpStatus.UNAUTHORIZED, "Войдите в аккаунт."))
                        // Logged in but refused; in this app that means a missing or old CSRF token.
                        .accessDeniedHandler((request, response, exception) ->
                                writeProblem(response, HttpStatus.FORBIDDEN, "Сессия устарела. Обновите страницу.")))
                // Do not remember the page that needed login: the frontend decides where to go.
                .requestCache(cache -> cache.disable());
        return http.build();
    }

    /** bcrypt, stored with a "{bcrypt}" prefix so the algorithm can be changed later. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    private void writeAccount(HttpServletResponse response, Authentication authentication) throws IOException {
        AccountPrincipal principal = (AccountPrincipal) authentication.getPrincipal();
        response.setStatus(HttpStatus.OK.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        json.writeValue(response.getOutputStream(), new AccountResponse(principal.email()));
    }

    private void writeProblem(HttpServletResponse response, HttpStatus status, String detail) throws IOException {
        response.setStatus(status.value());
        response.setCharacterEncoding("UTF-8");
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        json.writeValue(response.getOutputStream(), ProblemDetail.forStatusAndDetail(status, detail));
    }
}
