package vn.edu.ptit.quizpulse.auth.service;

import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DuplicateKeyException;
import vn.edu.ptit.quizpulse.api.ApiException;
import vn.edu.ptit.quizpulse.api.validation.InputValidator;
import vn.edu.ptit.quizpulse.auth.dto.RegistrationInput;
import vn.edu.ptit.quizpulse.user.model.Account;
import vn.edu.ptit.quizpulse.user.repository.AccountRepository;

@Service
@RequiredArgsConstructor
public class AccountService {
    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    private final InputValidator validation;

    @Transactional
    public Account register(RegistrationInput input) {
        validation.requireValidProperty(input, "username", "INVALID_USERNAME");
        validation.requireValidProperty(input, "password", "INVALID_PASSWORD");
        String normalized = input.username().toLowerCase(Locale.ROOT);
        try {
            return accounts.insert(normalized, passwords.encode(input.password()), Account.Role.USER);
        } catch (DuplicateKeyException ex) {
            throw ApiException.conflict("Tên đăng nhập đã được sử dụng.");
        }
    }

    @Bean
    ApplicationRunner bootstrapAdmin(AccountRepository accounts, PasswordEncoder encoder,
            @Value("${quizpulse.admin.username:admin}") String adminName,
            @Value("${quizpulse.admin.password:}") String password) {
        return args -> {
            if (password == null || password.isBlank())
                throw new IllegalStateException("ADMIN_PASSWORD phải được cấu hình khi khởi động.");
            RegistrationInput admin = new RegistrationInput(adminName, password);
            validation.requireValidProperty(admin, "password", "INVALID_PASSWORD");
            validation.requireValidProperty(admin, "username", "INVALID_USERNAME");
            String username = adminName.toLowerCase(Locale.ROOT);
            var existing = accounts.findByUsername(username);
            if (existing.isEmpty()) {
                accounts.insert(username, encoder.encode(password), Account.Role.ADMIN);
            } else if (existing.get().role() != Account.Role.ADMIN) {
                throw new IllegalStateException("ADMIN_USERNAME đã được sử dụng bởi tài khoản thường.");
            }
        };
    }
}
