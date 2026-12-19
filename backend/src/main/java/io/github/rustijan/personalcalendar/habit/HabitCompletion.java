package io.github.rustijan.personalcalendar.habit;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** "This habit was done on this day." The row itself is the mark. */
@Entity
@Table(name = "habit_completion")
public class HabitCompletion {

    /** The primary key is the pair (habit, day). */
    @Embeddable
    public record Key(
            @Column(name = "habit_id") Long habitId,
            @Column(name = "date") LocalDate date) {
    }

    @EmbeddedId
    private Key key;

    @Column(name = "completed_at", nullable = false)
    private Instant completedAt;

    protected HabitCompletion() {
    }

    public Key getKey() {
        return key;
    }
}
