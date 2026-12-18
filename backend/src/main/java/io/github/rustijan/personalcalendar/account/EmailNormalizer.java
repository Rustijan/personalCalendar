package io.github.rustijan.personalcalendar.account;

import java.util.Locale;

/** One rule for emails everywhere: trimmed and in lower case. */
final class EmailNormalizer {

    private EmailNormalizer() {
    }

    static String normalize(String email) {
        // Locale.ROOT: lower-casing must not depend on the server's language.
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
