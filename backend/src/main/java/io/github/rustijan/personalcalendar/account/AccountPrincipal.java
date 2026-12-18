package io.github.rustijan.personalcalendar.account;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * The logged-in user as Spring Security keeps it in the session.
 * Controllers receive it with {@code @AuthenticationPrincipal} and take the
 * account id from here, never from the request. That is what keeps users'
 * data apart (spec, F19).
 */
public record AccountPrincipal(long accountId, String email, String passwordHash) implements UserDetails {

    static AccountPrincipal from(UserAccount account) {
        return new AccountPrincipal(account.getId(), account.getEmail(), account.getPasswordHash());
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    /** No roles in this application: every account has the same rights. */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of();
    }

    /** Never print the hash, for example in logs. */
    @Override
    public String toString() {
        return "AccountPrincipal[accountId=" + accountId + ", email=" + email + "]";
    }
}
