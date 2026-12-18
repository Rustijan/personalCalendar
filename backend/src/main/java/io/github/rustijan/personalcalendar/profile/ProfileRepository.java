package io.github.rustijan.personalcalendar.profile;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProfileRepository extends JpaRepository<Profile, Long> {

    /** The only way profiles are looked up: by the logged-in account. */
    Optional<Profile> findByAccountId(Long accountId);
}
