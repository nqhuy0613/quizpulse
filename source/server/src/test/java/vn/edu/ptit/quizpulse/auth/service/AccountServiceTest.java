package vn.edu.ptit.quizpulse.auth.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.edu.ptit.quizpulse.api.ApiException;
import vn.edu.ptit.quizpulse.user.model.Account;
import vn.edu.ptit.quizpulse.user.repository.AccountRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AccountServiceTest {
    private AccountRepository repository;
    private PasswordEncoder encoder;
    private AccountService service;

    @BeforeEach
    void setup() {
        repository = mock(AccountRepository.class);
        encoder = mock(PasswordEncoder.class);
        service = new AccountService(repository, encoder);
        when(encoder.encode(anyString())).thenReturn("bcrypt-hash");
    }

    @Test
    void registersAsUserAndNormalizesUsername() {
        when(repository.insert(eq("student_01"), eq("bcrypt-hash"), eq(Account.Role.USER)))
            .thenReturn(new Account(7L, "student_01", "bcrypt-hash", Account.Role.USER));
        Account registered = service.register("Student_01", "password-123");
        assertEquals(Account.Role.USER, registered.role());
        verify(repository).insert("student_01", "bcrypt-hash", Account.Role.USER);
        verify(encoder).encode("password-123");
    }

    @Test
    void doesNotRegisterInvalidCredentials() {
        assertThrows(ApiException.class, () -> service.register("x", "password-123"));
        assertThrows(ApiException.class, () -> service.register("student", "123"));
        verifyNoInteractions(repository);
    }

    @Test
    void refusesDuplicateUsernames() {
        when(repository.insert(anyString(), anyString(), eq(Account.Role.USER)))
            .thenThrow(new DuplicateKeyException("duplicate"));
        ApiException ex = assertThrows(ApiException.class,
            () -> service.register("student", "password-123"));
        assertEquals("CONFLICT", ex.errorCode());
    }
}
