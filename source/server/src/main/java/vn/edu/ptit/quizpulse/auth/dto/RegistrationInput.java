package vn.edu.ptit.quizpulse.auth.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegistrationInput(
        @NotNull(message = RegistrationInput.USERNAME_ERROR)
        @Pattern(regexp = "[A-Za-z0-9_]{3,30}", message = RegistrationInput.USERNAME_ERROR)
        String username,
        @NotNull(message = RegistrationInput.PASSWORD_ERROR)
        @Size(min = 8, max = 72, message = RegistrationInput.PASSWORD_ERROR)
        String password) {
    private static final String USERNAME_ERROR = "Tên đăng nhập gồm 3–30 ký tự chữ, số hoặc dấu gạch dưới.";
    private static final String PASSWORD_ERROR = "Mật khẩu cần có 8–72 ký tự.";
}
