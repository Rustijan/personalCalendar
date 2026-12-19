package io.github.rustijan.personalcalendar.habit;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface HabitCompletionRepository extends Repository<HabitCompletion, HabitCompletion.Key> {

    @Query("""
            SELECT c FROM HabitCompletion c
            WHERE c.key.habitId IN :habitIds AND c.key.date BETWEEN :from AND :to
            ORDER BY c.key.date
            """)
    List<HabitCompletion> findBetween(Collection<Long> habitIds, LocalDate from, LocalDate to);

    /**
     * ON CONFLICT DO NOTHING: a second identical request (a double click) is
     * harmless, even if both arrive at the same moment.
     */
    @Modifying
    @Query(value = """
            INSERT INTO habit_completion (habit_id, date, completed_at)
            VALUES (:habitId, :date, :now)
            ON CONFLICT DO NOTHING
            """, nativeQuery = true)
    void mark(Long habitId, LocalDate date, Instant now);

    @Modifying
    @Query("DELETE FROM HabitCompletion c WHERE c.key.habitId = :habitId AND c.key.date = :date")
    void unmark(Long habitId, LocalDate date);
}
