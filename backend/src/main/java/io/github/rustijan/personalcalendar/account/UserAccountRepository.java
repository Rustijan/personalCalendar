package io.github.rustijan.personalcalendar.account;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    /** Callers pass the email already in lower case (see EmailNormalizer). */
    Optional<UserAccount> findByEmail(String email);

    boolean existsByEmail(String email);
}
