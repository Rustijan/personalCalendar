package io.github.rustijan.personalcalendar.profile;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class BirthDateRulesTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

    @Nested
    class Age {

        @Test
        void growsOnTheBirthdayItself() {
            assertThat(BirthDateRules.ageOn(LocalDate.of(1990, 6, 15), TODAY)).isEqualTo(36);
        }

        @Test
        void doesNotGrowTheDayBefore() {
            assertThat(BirthDateRules.ageOn(LocalDate.of(1990, 6, 16), TODAY)).isEqualTo(35);
        }

        @Test
        void isZeroForABabyBornToday() {
            assertThat(BirthDateRules.ageOn(TODAY, TODAY)).isZero();
        }

        @Test
        void bornOnLeapDayGrowsOnFirstMarchInOtherYears() {
            LocalDate leapDay = LocalDate.of(2008, 2, 29);
            assertThat(BirthDateRules.ageOn(leapDay, LocalDate.of(2026, 2, 28))).isEqualTo(17);
            assertThat(BirthDateRules.ageOn(leapDay, LocalDate.of(2026, 3, 1))).isEqualTo(18);
        }
    }

    @Nested
    class Validation {

        @Test
        void acceptsToday() {
            assertThat(BirthDateRules.validate(TODAY, TODAY)).isEmpty();
        }

        @Test
        void rejectsTomorrow() {
            assertThat(BirthDateRules.validate(TODAY.plusDays(1), TODAY))
                    .hasValue("Дата рождения не может быть в будущем.");
        }

        @Test
        void acceptsExactly120YearsAgo() {
            assertThat(BirthDateRules.validate(TODAY.minusYears(120), TODAY)).isEmpty();
        }

        @Test
        void rejectsMoreThan120YearsAgo() {
            assertThat(BirthDateRules.validate(TODAY.minusYears(120).minusDays(1), TODAY))
                    .hasValueSatisfying(message -> assertThat(message).contains("120 лет"));
        }

        @Test
        void rejectsMissingDate() {
            assertThat(BirthDateRules.validate(null, TODAY)).hasValue("Укажите дату рождения.");
        }
    }
}
