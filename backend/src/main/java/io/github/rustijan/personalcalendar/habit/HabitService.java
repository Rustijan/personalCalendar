package io.github.rustijan.personalcalendar.habit;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import io.github.rustijan.personalcalendar.common.CalendarDates;
import io.github.rustijan.personalcalendar.common.error.ApiException;
import io.github.rustijan.personalcalendar.habit.HabitDtos.CreateHabitRequest;
import io.github.rustijan.personalcalendar.habit.HabitDtos.DaySummary;
import io.github.rustijan.personalcalendar.habit.HabitDtos.HabitHistory;
import io.github.rustijan.personalcalendar.habit.HabitDtos.HabitOnDay;
import io.github.rustijan.personalcalendar.habit.HabitDtos.HistoryResponse;
import io.github.rustijan.personalcalendar.profile.Profile;
import io.github.rustijan.personalcalendar.profile.ProfileService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Habit rules (spec, section 8). Every method starts from the logged-in account. */
@Service
public class HabitService {

    private final HabitRepository habits;
    private final HabitCompletionRepository completions;
    private final ProfileService profiles;
    private final Clock clock;

    public HabitService(HabitRepository habits, HabitCompletionRepository completions,
                        ProfileService profiles, Clock clock) {
        this.habits = habits;
        this.completions = completions;
        this.profiles = profiles;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<HabitOnDay> listForDay(long accountId, LocalDate date) {
        CalendarDates.requireSupported(date);
        Profile profile = profiles.require(accountId);
        List<Habit> shown = habits.findActiveBetween(profile.getId(), date, date);
        Map<Long, Set<LocalDate>> marks = marksByHabit(shown, date, date);
        return shown.stream()
                .map(habit -> toResponse(habit, marks.containsKey(habit.getId())))
                .toList();
    }

    @Transactional
    public HabitOnDay create(long accountId, CreateHabitRequest request) {
        Profile profile = profiles.require(accountId);
        LocalDate today = profiles.today(profile);
        LocalDate startDate = request.startDate() == null ? today : request.startDate();
        if (startDate.isAfter(today)) {
            throw ApiException.invalidField("startDate", "Дата начала не может быть в будущем.");
        }
        if (startDate.isBefore(profile.getBirthDate())) {
            throw ApiException.invalidField("startDate", "Дата начала не может быть раньше даты рождения.");
        }
        Habit habit = habits.save(new Habit(profile.getId(), request.title().trim(), startDate, Instant.now(clock)));
        return toResponse(habit, false);
    }

    @Transactional
    public void rename(long accountId, long habitId, String title) {
        Habit habit = requireOwn(profiles.require(accountId), habitId);
        if (habit.isArchived()) {
            throw ApiException.invalidField("title", "Удалённую привычку нельзя переименовать.");
        }
        // No save() needed: Hibernate writes changes of a loaded entity at commit.
        habit.rename(title.trim());
    }

    /** "Delete" in the interface. Earlier days keep the habit and its marks. */
    @Transactional
    public void archive(long accountId, long habitId) {
        Profile profile = profiles.require(accountId);
        requireOwn(profile, habitId).archive(profiles.today(profile));
    }

    @Transactional
    public void mark(long accountId, long habitId, LocalDate date) {
        requireMarkable(accountId, habitId, date);
        completions.mark(habitId, date, Instant.now(clock));
    }

    @Transactional
    public void unmark(long accountId, long habitId, LocalDate date) {
        requireMarkable(accountId, habitId, date);
        completions.unmark(habitId, date);
    }

    @Transactional(readOnly = true)
    public HistoryResponse history(long accountId, LocalDate from, LocalDate to) {
        CalendarDates.requireRange(from, to);
        Profile profile = profiles.require(accountId);
        LocalDate today = profiles.today(profile);
        List<Habit> shown = habits.findActiveBetween(profile.getId(), from, to);
        Map<Long, Set<LocalDate>> marks = marksByHabit(shown, from, to);

        List<DaySummary> days = from.datesUntil(to.plusDays(1))
                .map(day -> summarize(day, shown, marks))
                .toList();
        List<HabitHistory> perHabit = shown.stream()
                .map(habit -> new HabitHistory(
                        habit.getId(),
                        habit.getTitle(),
                        habit.isArchived(),
                        (int) from.datesUntil(to.plusDays(1))
                                .filter(day -> !day.isAfter(today) && habit.isActiveOn(day))
                                .count(),
                        List.copyOf(marks.getOrDefault(habit.getId(), Set.of()))))
                .toList();
        return new HistoryResponse(days, perHabit);
    }

    private static DaySummary summarize(LocalDate day, List<Habit> habits, Map<Long, Set<LocalDate>> marks) {
        List<Habit> active = habits.stream().filter(habit -> habit.isActiveOn(day)).toList();
        int completed = (int) active.stream()
                .filter(habit -> marks.getOrDefault(habit.getId(), Set.of()).contains(day))
                .count();
        return new DaySummary(day, completed, active.size());
    }

    /**
     * Marks per habit, in date order. One query for all habits. A mark made on
     * the day the habit was deleted is left out: the habit is not shown that day.
     */
    private Map<Long, Set<LocalDate>> marksByHabit(List<Habit> shown, LocalDate from, LocalDate to) {
        Map<Long, Set<LocalDate>> result = new HashMap<>();
        if (shown.isEmpty()) {
            return result;
        }
        Map<Long, Habit> byId = new HashMap<>();
        shown.forEach(habit -> byId.put(habit.getId(), habit));
        for (HabitCompletion completion : completions.findBetween(byId.keySet(), from, to)) {
            HabitCompletion.Key key = completion.getKey();
            if (byId.get(key.habitId()).isActiveOn(key.date())) {
                result.computeIfAbsent(key.habitId(), id -> new TreeSet<>()).add(key.date());
            }
        }
        return result;
    }

    /** Past days and today can be changed; future days, and days without the habit, cannot. */
    private void requireMarkable(long accountId, long habitId, LocalDate date) {
        CalendarDates.requireSupported(date);
        Profile profile = profiles.require(accountId);
        Habit habit = requireOwn(profile, habitId);
        if (date.isAfter(profiles.today(profile))) {
            throw ApiException.invalidField("date", "Будущий день отметить нельзя: он ещё не наступил.");
        }
        if (!habit.isActiveOn(date)) {
            throw ApiException.invalidField("date", "В этот день привычки не было.");
        }
    }

    /** 404 for someone else's habit too: its existence is not revealed. */
    private Habit requireOwn(Profile profile, long habitId) {
        return habits.findByIdAndProfileId(habitId, profile.getId())
                .orElseThrow(() -> ApiException.notFound("Привычка не найдена."));
    }

    private static HabitOnDay toResponse(Habit habit, boolean completed) {
        return new HabitOnDay(habit.getId(), habit.getTitle(), habit.getStartDate(), habit.isArchived(), completed);
    }
}
