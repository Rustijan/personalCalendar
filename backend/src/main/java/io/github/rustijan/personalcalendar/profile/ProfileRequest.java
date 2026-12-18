package io.github.rustijan.personalcalendar.profile;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of PUT /api/profile. Checks that need "today" or the database
 * (birth date range, time zone, topic codes) are done in ProfileService.
 */
public record ProfileRequest(
        @NotBlank(message = "Введите имя.")
        @Size(max = 50, message = "Имя должно быть не длиннее 50 символов.")
        String name,

        @NotNull(message = "Укажите дату рождения.")
        LocalDate birthDate,

        @NotBlank(message = "Не удалось определить часовой пояс.")
        String timeZone,

        @NotNull(message = "Передайте список интересов, можно пустой.")
        List<String> interests) {
}
