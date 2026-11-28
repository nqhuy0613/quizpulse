package vn.edu.ptit.quizpulse.auth.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Service;
import vn.edu.ptit.quizpulse.api.ApiException;
import vn.edu.ptit.quizpulse.auth.dto.Credentials;
import vn.edu.ptit.quizpulse.room.RoomService;
import vn.edu.ptit.quizpulse.security.model.AccountPrincipal;
import vn.edu.ptit.quizpulse.security.model.ClientIdentity;
import vn.edu.ptit.quizpulse.security.service.IdentityService;
import vn.edu.ptit.quizpulse.security.service.SimpleRateLimiter;

@Service
public class AuthService {
    private final AccountService accounts;
    private final AuthSessionService sessions;
    private final IdentityService identities;
    private final RoomService rooms;
    private final SimpleRateLimiter rateLimiter;

    public AuthService(AccountService accounts, AuthSessionService sessions, IdentityService identities,
            RoomService rooms, SimpleRateLimiter rateLimiter) {
        this.accounts = accounts;
        this.sessions = sessions;
        this.identities = identities;
        this.rooms = rooms;
        this.rateLimiter = rateLimiter;
    }

    public Map<String, Object> session(HttpServletRequest request, HttpServletResponse response, CsrfToken csrf) {
        // cho guest cap cookies vao response
        identities.current(request, response);
        AccountPrincipal user = identities.currentUser();
        Map<String, Object> payload = new LinkedHashMap<>();
        if (user != null) {
            payload.put("authenticated", true);
            payload.put("username", user.username());
            payload.put("role", user.role().name());
        } else {
            payload.put("authenticated", false);
            payload.put("role", "GUEST");
        }
        payload.put("csrfToken", csrf.getToken());
        return payload;
    }

    public Map<String, Object> register(Credentials credentials, HttpServletRequest request,
            HttpServletResponse response) {
        rateLimiter.check("register", request, 8);
        ensureGuestCanAuthenticate(request);
        if (credentials == null) throw ApiException.bad("INVALID_INPUT", "Thiếu dữ liệu đăng ký.");
        var account = accounts.register(credentials.username(), credentials.password());
        sessions.authenticate(account.username(), credentials.password(), request, response);
        return Map.of("username", account.username(), "role", "USER", "authenticated", true);
    }

    public Map<String, Object> login(Credentials credentials, HttpServletRequest request,
            HttpServletResponse response) {
        rateLimiter.check("login", request, 12);
        ensureGuestCanAuthenticate(request);
        if (credentials == null || credentials.username() == null || credentials.password() == null)
            throw ApiException.bad("INVALID_INPUT", "Thiếu tên đăng nhập hoặc mật khẩu.");
        AccountPrincipal user = sessions.authenticate(credentials.username().toLowerCase(Locale.ROOT),
                credentials.password(), request, response);
        return Map.of("username", user.username(), "role", user.role().name(), "authenticated", true);
    }

    public Map<String, String> logout(HttpServletRequest request) {
        AccountPrincipal user = identities.requireUser();
        if (rooms.current(ClientIdentity.user(user.id())).isPresent())
            throw ApiException.conflict("Hãy rời phòng trước khi đăng xuất.");
        sessions.logout(request);
        return Map.of("status", "ok");
    }

    private void ensureGuestCanAuthenticate(HttpServletRequest request) {
        if (identities.currentUser() != null)
            throw ApiException.conflict("Bạn đã đăng nhập. Hãy đăng xuất trước khi đổi tài khoản.");
        ClientIdentity guest = identities.existingGuest(request);
        if (guest != null && rooms.current(guest).isPresent())
            throw ApiException.conflict("Hãy rời phòng đang chơi trước khi đăng nhập hoặc đăng ký.");
    }
}
