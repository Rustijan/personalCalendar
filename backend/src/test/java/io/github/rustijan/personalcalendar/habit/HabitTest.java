package io.github.rustijan.personalcalendar.habit;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class HabitTest {

    private static final LocalDate START = LocalDate.of(2026, 6, 10);

    private final Habit habit = new Habit(1L, "Зарядка", START, Instant.EPOCH);

    @Test
    void isShownFromItsStartDate() {
        assertThat(habit.isActiveOn(START.minusDays(1))).isFalse();
        assertThat(habit.isActiveOn(START)).isTrue();
        assertThat(habit.isActiveOn(START.plusYears(5))).isTrue();
    }

    @Test
    void isHiddenFromTheArchiveDayOn() {
        habit.archive(LocalDate.of(2026, 6, 15));

        assertThat(habit.isActiveOn(LocalDate.of(2026, 6, 14))).isTrue();
        assertThat(habit.isActiveOn(LocalDate.of(2026, 6, 15))).isFalse();
    }

    @Test
    void archivingTwiceKeepsTheFirstDate() {
        habit.archive(LocalDate.of(2026, 6, 15));
        habit.archive(LocalDate.of(2026, 6, 20));

        assertThat(habit.isActiveOn(LocalDate.of(2026, 6, 16))).isFalse();
    }

    @Test
    void archiveDateIsNeverBeforeTheStart() {
        habit.archive(START.minusDays(1));

        assertThat(habit.isArchived()).isTrue();
        assertThat(habit.isActiveOn(START)).isFalse();
    }
}
