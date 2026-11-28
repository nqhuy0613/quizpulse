package vn.edu.ptit.quizpulse.auth.service;

import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DuplicateKeyException;
import vn.edu.ptit.quizpulse.api.ApiException;
import vn.edu.ptit.quizpulse.user.model.Account;
import vn.edu.ptit.quizpulse.user.repository.AccountRepository;

@Service
public class AccountService {
    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    public AccountService(AccountRepository accounts, PasswordEncoder passwords) {
        this.accounts = accounts; this.passwords = passwords;
    }

    @Transactional
    public Account register(String username, String password) {
        String normalized = normalize(username);
        validatePassword(password);
        try {
            return accounts.insert(normalized, passwords.encode(password), Account.Role.USER);
        } catch (DuplicateKeyException ex) {
            throw ApiException.conflict("Tên đăng nhập đã được sử dụng.");
        }
    }

    private static String normalize(String value) {
        if (value == null || !value.matches("[A-Za-z0-9_]{3,30}"))
            throw ApiException.bad("INVALID_USERNAME", "Tên đăng nhập gồm 3–30 ký tự chữ, số hoặc dấu gạch dưới.");
        return value.toLowerCase(Locale.ROOT);
    }

    private static void validatePassword(String value) {
        if (value == null || value.length() < 8 || value.length() > 72)
            throw ApiException.bad("INVALID_PASSWORD", "Mật khẩu cần có 8–72 ký tự.");
    }

    @Bean
    ApplicationRunner bootstrapAdmin(AccountRepository accounts, PasswordEncoder encoder,
            @Value("${quizpulse.admin.username:admin}") String adminName,
            @Value("${quizpulse.admin.password:}") String password) {
        return args -> {
            if (password == null || password.isBlank())
                throw new IllegalStateException("ADMIN_PASSWORD phải được cấu hình khi khởi động.");
            validatePassword(password);
            String username = normalize(adminName);
            var existing = accounts.findByUsername(username);
            if (existing.isEmpty()) {
                accounts.insert(username, encoder.encode(password), Account.Role.ADMIN);
            } else if (existing.get().role() != Account.Role.ADMIN) {
                throw new IllegalStateException("ADMIN_USERNAME đã được sử dụng bởi tài khoản thường.");
            }
        };
    }
}
