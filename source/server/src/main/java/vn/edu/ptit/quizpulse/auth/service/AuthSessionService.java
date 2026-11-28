package vn.edu.ptit.quizpulse.auth.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Service;
import vn.edu.ptit.quizpulse.api.ApiException;
import vn.edu.ptit.quizpulse.security.model.AccountPrincipal;

@Service
public class AuthSessionService {
    private final AuthenticationManager authenticationManager;
    private final HttpSessionSecurityContextRepository contextRepository;

    public AuthSessionService(AuthenticationManager authenticationManager,
            HttpSessionSecurityContextRepository contextRepository) {
        this.authenticationManager = authenticationManager;
        this.contextRepository = contextRepository;
    }

    public AccountPrincipal authenticate(String username, String password, HttpServletRequest request,
            HttpServletResponse response) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, password));
        } catch (BadCredentialsException ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Sai tên đăng nhập hoặc mật khẩu.");
        }
        // A new HTTP session prevents session fixation and separates guest/account identities.
        invalidateSession(request);
        request.getSession(true);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contextRepository.saveContext(context, request, response);
        return (AccountPrincipal) authentication.getPrincipal();
    }

    public void logout(HttpServletRequest request) {
        invalidateSession(request);
        SecurityContextHolder.clearContext();
    }

    private static void invalidateSession(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
    }
}
