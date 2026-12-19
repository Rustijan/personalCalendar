package io.github.rustijan.personalcalendar.habit;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Every query filters by profile, so one user cannot reach another's habits. */
public interface HabitRepository extends JpaRepository<Habit, Long> {

    Optional<Habit> findByIdAndProfileId(Long id, Long profileId);

    /** Habits shown on at least one day of the period (both ends included). */
    @Query("""
            SELECT h FROM Habit h
            WHERE h.profileId = :profileId
              AND h.startDate <= :to
              AND (h.archivedOn IS NULL OR h.archivedOn > :from)
            ORDER BY h.id
            """)
    List<Habit> findActiveBetween(Long profileId, LocalDate from, LocalDate to);
}
