package io.github.rustijan.personalcalendar.common;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import io.github.rustijan.personalcalendar.common.error.ApiException;

/** Limits for dates that arrive in addresses, such as ?date=2026-12-18. */
public final class CalendarDates {

    /** The calendar in the interface has the same limits (selectedDay.ts). */
    public static final LocalDate MIN = LocalDate.of(1900, 1, 1);
    public static final LocalDate MAX = LocalDate.of(2100, 12, 31);

    static final int MAX_RANGE_DAYS = 366;

    private CalendarDates() {
    }

    public static void requireSupported(LocalDate date) {
        if (date.isBefore(MIN) || date.isAfter(MAX)) {
            throw ApiException.invalidField("date", "Календарь работает с датами от 1900 до 2100 года.");
        }
    }

    /** Both ends are included. The limit keeps one request from asking for centuries. */
    public static void requireRange(LocalDate from, LocalDate to) {
        requireSupported(from);
        requireSupported(to);
        if (from.isAfter(to)) {
            throw ApiException.invalidField("from", "Начало периода не может быть позже конца.");
        }
        if (ChronoUnit.DAYS.between(from, to) >= MAX_RANGE_DAYS) {
            throw ApiException.invalidField("to", "Период не может быть длиннее 366 дней.");
        }
    }
}
