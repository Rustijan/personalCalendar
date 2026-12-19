package io.github.rustijan.personalcalendar.habit;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request and response bodies of the habits API. */
public final class HabitDtos {

    private HabitDtos() {
    }

    /** @param startDate optional; today when missing */
    public record CreateHabitRequest(
            @NotBlank(message = "Введите название привычки.")
            @Size(max = 100, message = "Название должно быть не длиннее 100 символов.")
            String title,
            LocalDate startDate) {
    }

    public record RenameHabitRequest(
            @NotBlank(message = "Введите название привычки.")
            @Size(max = 100, message = "Название должно быть не длиннее 100 символов.")
            String title) {
    }

    /**
     * One habit on one day.
     *
     * @param archived  the habit was deleted later; it is shown here as history
     * @param completed the mark of the requested day
     */
    public record HabitOnDay(long id, String title, LocalDate startDate, boolean archived, boolean completed) {
    }

    /** @param days one entry per day of the period, for the calendar */
    public record HistoryResponse(List<DaySummary> days, List<HabitHistory> habits) {
    }

    /** How many of the day's habits were done, e.g. 2 of 3. */
    public record DaySummary(LocalDate date, int completed, int total) {
    }

    /**
     * @param activeDays     days of the period, up to today, on which the habit was shown
     * @param completedDates the days it was done
     */
    public record HabitHistory(long id, String title, boolean archived, int activeDays,
                               List<LocalDate> completedDates) {
    }
}
