package vn.edu.ptit.quizpulse.auth.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import vn.edu.ptit.quizpulse.api.ApiException;
import vn.edu.ptit.quizpulse.auth.service.AccountService;
import vn.edu.ptit.quizpulse.security.model.AccountPrincipal;
import vn.edu.ptit.quizpulse.security.model.ClientIdentity;
import vn.edu.ptit.quizpulse.security.service.GuestRegistry;
import vn.edu.ptit.quizpulse.security.service.IdentityService;
import vn.edu.ptit.quizpulse.security.service.SimpleRateLimiter;
import vn.edu.ptit.quizpulse.room.RoomService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    public record Credentials(String username, String password) { }
    private final AccountService accounts;
    private final AuthenticationManager authenticationManager;
    private final HttpSessionSecurityContextRepository contextRepository;
    private final IdentityService identities;
    private final GuestRegistry guests;
    private final RoomService rooms;
    private final SimpleRateLimiter rateLimiter;

    public AuthController(AccountService accounts, AuthenticationManager authenticationManager,
            HttpSessionSecurityContextRepository contextRepository, IdentityService identities,
            GuestRegistry guests, RoomService rooms, SimpleRateLimiter rateLimiter) {
        this.accounts = accounts;
        this.authenticationManager = authenticationManager;
        this.contextRepository = contextRepository;
        this.identities = identities;
        this.guests = guests;
        this.rooms = rooms;
        this.rateLimiter = rateLimiter;
    }

    // guest hay da login --> csrf token can gui tiep theo
    @GetMapping("/session")
    public Map<String, Object> session(HttpServletRequest request, HttpServletResponse response, CsrfToken csrf) {
        // cho guest cap cookies vao response
        identities.current(request, response);
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Map<String, Object> payload = new LinkedHashMap<>();
        if (authentication != null && authentication.getPrincipal() instanceof AccountPrincipal user) {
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

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody Credentials credentials, HttpServletRequest request,
            HttpServletResponse response) {
        rateLimiter.check("register", request, 8);
        ensureNotAuthenticated();
        ensureNotPlayingAsGuest(request);
        if (credentials == null) throw ApiException.bad("INVALID_INPUT", "Thiếu dữ liệu đăng ký.");
        var account = accounts.register(credentials.username(), credentials.password());
        authenticate(account.username(), credentials.password(), request, response);
        return Map.of("username", account.username(), "role", "USER", "authenticated", true);
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Credentials credentials, HttpServletRequest request,
            HttpServletResponse response) {
        rateLimiter.check("login", request, 12);
        ensureNotAuthenticated();
        ensureNotPlayingAsGuest(request);
        if (credentials == null || credentials.username() == null || credentials.password() == null)
            throw ApiException.bad("INVALID_INPUT", "Thiếu tên đăng nhập hoặc mật khẩu.");
        AccountPrincipal user = authenticate(credentials.username().toLowerCase(java.util.Locale.ROOT),
            credentials.password(), request, response);
        return Map.of("username", user.username(), "role", user.role().name(), "authenticated", true);
    }

    private static void ensureNotAuthenticated() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AccountPrincipal) {
            throw ApiException.conflict("Bạn đã đăng nhập. Hãy đăng xuất trước khi đổi tài khoản.");
        }
    }

    private void ensureNotPlayingAsGuest(HttpServletRequest request) {
        String guestId = guests.lookup(request);
        if (guestId != null && rooms.current(ClientIdentity.guest(guestId)).isPresent())
            throw ApiException.conflict("Hãy rời phòng đang chơi trước khi đăng nhập hoặc đăng ký.");
    }

    private AccountPrincipal authenticate(String username, String password, HttpServletRequest request,
            HttpServletResponse response) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, password));
        } catch (BadCredentialsException ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Sai tên đăng nhập hoặc mật khẩu.");
        }
        // A new HTTP session prevents session fixation and separates guest/account identities.
        HttpSession oldSession = request.getSession(false);
        if (oldSession != null) oldSession.invalidate();
        request.getSession(true);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contextRepository.saveContext(context, request, response);
        return (AccountPrincipal) authentication.getPrincipal();
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpServletRequest request) {
        AccountPrincipal user = identities.requireUser();
        if (rooms.current(ClientIdentity.user(user.id())).isPresent())
            throw ApiException.conflict("Hãy rời phòng trước khi đăng xuất.");
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        SecurityContextHolder.clearContext();
        return Map.of("status", "ok");
    }
}
