package vn.edu.ptit.quizpulse.auth.service;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import vn.edu.ptit.quizpulse.api.ApiException;
import vn.edu.ptit.quizpulse.api.validation.InputValidator;
import vn.edu.ptit.quizpulse.auth.dto.Credentials;
import vn.edu.ptit.quizpulse.auth.dto.RegistrationInput;
import vn.edu.ptit.quizpulse.room.dto.JoinReceipt;
import vn.edu.ptit.quizpulse.room.service.RoomService;
import vn.edu.ptit.quizpulse.security.model.AccountPrincipal;
import vn.edu.ptit.quizpulse.security.model.ClientIdentity;
import vn.edu.ptit.quizpulse.security.service.IdentityService;
import vn.edu.ptit.quizpulse.security.service.SimpleRateLimiter;
import vn.edu.ptit.quizpulse.user.model.Account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AuthServiceTest {
    private final AccountService accounts = mock(AccountService.class);
    private final AuthSessionService sessions = mock(AuthSessionService.class);
    private final IdentityService identities = mock(IdentityService.class);
    private final RoomService rooms = mock(RoomService.class);
    private final InputValidator validation = mock(InputValidator.class);
    private final AuthService auth = new AuthService(accounts, sessions, identities, rooms,
            mock(SimpleRateLimiter.class), validation);
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @Test
    void guestInRoomCannotRegisterOrLogin() {
        ClientIdentity guest = ClientIdentity.guest("guest-id");
        when(identities.existingGuest(request)).thenReturn(guest);
        when(rooms.current(guest)).thenReturn(currentRoom());
        RegistrationInput registration = new RegistrationInput(null, null);
        Credentials credentials = new Credentials(null, null);

        ApiException registerError = assertThrows(ApiException.class,
                () -> auth.register(registration, request, response));
        ApiException loginError = assertThrows(ApiException.class,
                () -> auth.login(credentials, request, response));

        assertEquals("CONFLICT", registerError.errorCode());
        assertEquals("CONFLICT", loginError.errorCode());
        verifyNoInteractions(accounts, sessions, validation);
    }

    @Test
    void accountInRoomCannotLogout() {
        AccountPrincipal user = new AccountPrincipal(7L, "player", "unused", Account.Role.USER);
        when(identities.requireUser()).thenReturn(user);
        when(rooms.current(ClientIdentity.user(user.id()))).thenReturn(currentRoom());

        ApiException error = assertThrows(ApiException.class, () -> auth.logout(request));

        assertEquals("CONFLICT", error.errorCode());
        verifyNoInteractions(sessions);
    }

    private static Optional<JoinReceipt> currentRoom() {
        return Optional.of(new JoinReceipt("ABC234", "player-id", "player-token", "Player", false));
    }
}
