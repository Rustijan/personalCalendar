package io.github.rustijan.personalcalendar.account;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;

import io.github.rustijan.personalcalendar.common.error.ApiException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

    /** bcrypt reads only the first 72 bytes; a longer password would be silently cut. */
    static final int MAX_PASSWORD_BYTES = 72;

    static final String EMAIL_TAKEN = "Этот email уже зарегистрирован. Войдите или используйте другой.";

    private final UserAccountRepository accounts;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public AccountService(UserAccountRepository accounts, PasswordEncoder passwordEncoder, Clock clock) {
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    /**
     * Creates an account. It does not log in: the frontend calls the normal
     * login right after, so there is only one login path to secure and test.
     */
    @Transactional
    public UserAccount register(RegisterRequest request) {
        String email = EmailNormalizer.normalize(request.email());
        if (request.password().getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw ApiException.invalidField("password", "Пароль слишком длинный: используйте до 72 латинских символов.");
        }
        if (accounts.existsByEmail(email)) {
            throw ApiException.conflict("email", EMAIL_TAKEN);
        }
        try {
            String hash = passwordEncoder.encode(request.password());
            return accounts.saveAndFlush(new UserAccount(email, hash, Instant.now(clock)));
        } catch (DataIntegrityViolationException exception) {
            // Two registrations with the same email at the same moment:
            // the UNIQUE constraint in the database stops the second one.
            throw ApiException.conflict("email", EMAIL_TAKEN);
        }
    }
}
