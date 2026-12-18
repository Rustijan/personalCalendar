package io.github.rustijan.personalcalendar.profile;

import java.time.LocalDate;
import java.util.List;

/** What GET and PUT /api/profile return. Age and zodiac are calculated, not stored. */
public record ProfileResponse(
        String name,
        LocalDate birthDate,
        int age,
        Zodiac zodiac,
        String timeZone,
        List<String> interests) {

    /**
     * @param from first day of the sign, "MM-dd"
     * @param to   last day of the sign, "MM-dd"
     */
    public record Zodiac(String code, String name, String symbol, String from, String to) {

        static Zodiac of(ZodiacSign sign) {
            return new Zodiac(sign.name(), sign.nameRu(), sign.symbol(),
                    monthDay(sign.start().getMonthValue(), sign.start().getDayOfMonth()),
                    monthDay(sign.end().getMonthValue(), sign.end().getDayOfMonth()));
        }

        private static String monthDay(int month, int day) {
            return "%02d-%02d".formatted(month, day);
        }
    }
}
