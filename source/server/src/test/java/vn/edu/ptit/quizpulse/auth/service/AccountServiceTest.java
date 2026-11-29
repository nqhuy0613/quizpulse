package vn.edu.ptit.quizpulse.auth.service;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.edu.ptit.quizpulse.api.ApiException;
import vn.edu.ptit.quizpulse.api.validation.InputValidator;
import vn.edu.ptit.quizpulse.auth.dto.RegistrationInput;
import vn.edu.ptit.quizpulse.user.model.Account;
import vn.edu.ptit.quizpulse.user.repository.AccountRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AccountServiceTest {
    private static final ValidatorFactory VALIDATORS = Validation.buildDefaultValidatorFactory();
    private AccountRepository repository;
    private PasswordEncoder encoder;
    private AccountService service;

    @BeforeEach
    void setup() {
        repository = mock(AccountRepository.class);
        encoder = mock(PasswordEncoder.class);
        service = new AccountService(repository, encoder, new InputValidator(VALIDATORS.getValidator()));
        when(encoder.encode(anyString())).thenReturn("bcrypt-hash");
    }

    @AfterAll
    static void closeValidators() {
        VALIDATORS.close();
    }

    @Test
    void registersAsUserAndNormalizesUsername() {
        when(repository.insert(eq("student_01"), eq("bcrypt-hash"), eq(Account.Role.USER)))
            .thenReturn(new Account(7L, "student_01", "bcrypt-hash", Account.Role.USER));
        Account registered = service.register(new RegistrationInput("Student_01", "password-123"));
        assertEquals(Account.Role.USER, registered.role());
        verify(repository).insert("student_01", "bcrypt-hash", Account.Role.USER);
        verify(encoder).encode("password-123");
    }

    @Test
    void doesNotRegisterInvalidCredentials() {
        ApiException username = assertThrows(ApiException.class,
                () -> service.register(new RegistrationInput("x", "123")));
        ApiException password = assertThrows(ApiException.class,
                () -> service.register(new RegistrationInput("student", "123")));
        assertEquals("INVALID_USERNAME", username.errorCode());
        assertEquals("INVALID_PASSWORD", password.errorCode());
        verifyNoInteractions(repository);
    }

    @Test
    void refusesDuplicateUsernames() {
        when(repository.insert(anyString(), anyString(), eq(Account.Role.USER)))
            .thenThrow(new DuplicateKeyException("duplicate"));
        ApiException ex = assertThrows(ApiException.class,
            () -> service.register(new RegistrationInput("student", "password-123")));
        assertEquals("CONFLICT", ex.errorCode());
    }
}
