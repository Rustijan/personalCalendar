package io.github.rustijan.personalcalendar.account;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/auth/register. Messages are shown under the form fields. */
public record RegisterRequest(
        @NotBlank(message = "Введите email.")
        @Email(message = "Введите email в формате name@example.ru.")
        @Size(max = 254, message = "Email слишком длинный.")
        String email,

        @NotBlank(message = "Введите пароль.")
        @Size(min = 8, message = "Пароль должен быть не короче 8 символов.")
        String password) {

    /** Never print the password, for example in logs. */
    @Override
    public String toString() {
        return "RegisterRequest[email=" + email + "]";
    }
}
