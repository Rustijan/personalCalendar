package io.github.rustijan.personalcalendar.account;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Registration and the current user. Login and logout are handled by
 * Spring Security itself (see SecurityConfig), not by a controller.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public record AccountResponse(String email) {
    }

    public record CsrfResponse(String headerName, String token) {
    }

    private final AccountService accountService;

    public AuthController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse register(@Valid @RequestBody RegisterRequest request) {
        return new AccountResponse(accountService.register(request).getEmail());
    }

    /** Who is logged in. Without a session Spring Security answers 401 before this runs. */
    @GetMapping("/me")
    public AccountResponse me(@AuthenticationPrincipal AccountPrincipal principal) {
        return new AccountResponse(principal.email());
    }

    /**
     * Reading the token makes Spring Security send it as the XSRF-TOKEN cookie.
     * The frontend calls this when it has no token yet, e.g. before registering.
     */
    @GetMapping("/csrf")
    public CsrfResponse csrf(CsrfToken token) {
        return new CsrfResponse(token.getHeaderName(), token.getToken());
    }
}
