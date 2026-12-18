package io.github.rustijan.personalcalendar.profile;

import java.time.LocalDate;
import java.time.Period;
import java.util.Optional;

/**
 * Pure date rules for the profile: validation and age. No database, no clock:
 * "today" is passed in, which makes every case easy to test.
 */
public final class BirthDateRules {

    static final int MAX_AGE_YEARS = 120;

    private BirthDateRules() {
    }

    /** Full years lived on {@code today}. Born on 29 February: the age grows on 1 March in other years. */
    public static int ageOn(LocalDate birthDate, LocalDate today) {
        return Period.between(birthDate, today).getYears();
    }

    /** A Russian error message, or empty when the date is acceptable. */
    public static Optional<String> validate(LocalDate birthDate, LocalDate today) {
        if (birthDate == null) {
            return Optional.of("Укажите дату рождения.");
        }
        if (birthDate.isAfter(today)) {
            return Optional.of("Дата рождения не может быть в будущем.");
        }
        if (birthDate.isBefore(today.minusYears(MAX_AGE_YEARS))) {
            return Optional.of("Дата рождения не может быть раньше чем " + MAX_AGE_YEARS + " лет назад.");
        }
        return Optional.empty();
    }
}
