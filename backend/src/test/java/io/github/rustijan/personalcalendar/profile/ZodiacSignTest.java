package io.github.rustijan.personalcalendar.profile;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ZodiacSignTest {

    /** The first and last day of every sign: 24 boundary cases. */
    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({
            "2000-12-22, CAPRICORN", "2000-01-19, CAPRICORN",
            "2000-01-20, AQUARIUS", "2000-02-18, AQUARIUS",
            "2000-02-19, PISCES", "2000-03-20, PISCES",
            "2000-03-21, ARIES", "2000-04-19, ARIES",
            "2000-04-20, TAURUS", "2000-05-20, TAURUS",
            "2000-05-21, GEMINI", "2000-06-20, GEMINI",
            "2000-06-21, CANCER", "2000-07-22, CANCER",
            "2000-07-23, LEO", "2000-08-22, LEO",
            "2000-08-23, VIRGO", "2000-09-22, VIRGO",
            "2000-09-23, LIBRA", "2000-10-22, LIBRA",
            "2000-10-23, SCORPIO", "2000-11-21, SCORPIO",
            "2000-11-22, SAGITTARIUS", "2000-12-21, SAGITTARIUS",
    })
    void boundaries(LocalDate birthDate, ZodiacSign expected) {
        assertThat(ZodiacSign.of(birthDate)).isEqualTo(expected);
    }

    @Test
    void leapDayIsPisces() {
        assertThat(ZodiacSign.of(LocalDate.of(2004, 2, 29))).isEqualTo(ZodiacSign.PISCES);
    }

    @Test
    void newYearIsCapricorn() {
        assertThat(ZodiacSign.of(LocalDate.of(1999, 12, 31))).isEqualTo(ZodiacSign.CAPRICORN);
        assertThat(ZodiacSign.of(LocalDate.of(2000, 1, 1))).isEqualTo(ZodiacSign.CAPRICORN);
    }

    @Test
    void everyDayOfALeapYearHasASign() {
        for (LocalDate day = LocalDate.of(2000, 1, 1); day.getYear() == 2000; day = day.plusDays(1)) {
            assertThat(ZodiacSign.of(day)).isNotNull();
        }
    }
}
