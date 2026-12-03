package vn.edu.ptit.quizpulse.auth.dto;

import jakarta.validation.constraints.NotNull;

public record Credentials(
        @NotNull(message = Credentials.MISSING_CREDENTIALS) String username,
        @NotNull(message = Credentials.MISSING_CREDENTIALS) String password) {
    public static final String MISSING_CREDENTIALS = "Thiếu tên đăng nhập hoặc mật khẩu.";
}
