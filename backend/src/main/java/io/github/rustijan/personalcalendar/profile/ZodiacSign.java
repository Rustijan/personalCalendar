package io.github.rustijan.personalcalendar.profile;

import java.time.LocalDate;
import java.time.MonthDay;

/**
 * Western zodiac signs with one fixed table of dates (spec, section 8).
 * The real boundaries move by a day in some years; a fixed table keeps the
 * result predictable and testable. Each sign starts on {@code start}.
 */
public enum ZodiacSign {
    CAPRICORN("Козерог", "♑", MonthDay.of(12, 22), MonthDay.of(1, 19)),
    AQUARIUS("Водолей", "♒", MonthDay.of(1, 20), MonthDay.of(2, 18)),
    PISCES("Рыбы", "♓", MonthDay.of(2, 19), MonthDay.of(3, 20)),
    ARIES("Овен", "♈", MonthDay.of(3, 21), MonthDay.of(4, 19)),
    TAURUS("Телец", "♉", MonthDay.of(4, 20), MonthDay.of(5, 20)),
    GEMINI("Близнецы", "♊", MonthDay.of(5, 21), MonthDay.of(6, 20)),
    CANCER("Рак", "♋", MonthDay.of(6, 21), MonthDay.of(7, 22)),
    LEO("Лев", "♌", MonthDay.of(7, 23), MonthDay.of(8, 22)),
    VIRGO("Дева", "♍", MonthDay.of(8, 23), MonthDay.of(9, 22)),
    LIBRA("Весы", "♎", MonthDay.of(9, 23), MonthDay.of(10, 22)),
    SCORPIO("Скорпион", "♏", MonthDay.of(10, 23), MonthDay.of(11, 21)),
    SAGITTARIUS("Стрелец", "♐", MonthDay.of(11, 22), MonthDay.of(12, 21));

    private final String nameRu;
    private final String symbol;
    private final MonthDay start;
    private final MonthDay end;

    ZodiacSign(String nameRu, String symbol, MonthDay start, MonthDay end) {
        this.nameRu = nameRu;
        this.symbol = symbol;
        this.start = start;
        this.end = end;
    }

    public static ZodiacSign of(LocalDate birthDate) {
        MonthDay day = MonthDay.from(birthDate);
        // Capricorn crosses New Year: 22 December to 19 January.
        if (!day.isBefore(CAPRICORN.start) || !day.isAfter(CAPRICORN.end)) {
            return CAPRICORN;
        }
        for (ZodiacSign sign : values()) {
            if (!day.isBefore(sign.start) && !day.isAfter(sign.end)) {
                return sign;
            }
        }
        throw new IllegalStateException("The table does not cover " + day);
    }

    public String nameRu() {
        return nameRu;
    }

    public String symbol() {
        return symbol;
    }

    public MonthDay start() {
        return start;
    }

    public MonthDay end() {
        return end;
    }
}
