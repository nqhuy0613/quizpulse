package vn.edu.ptit.quizpulse.auth.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.ptit.quizpulse.auth.dto.Credentials;
import vn.edu.ptit.quizpulse.auth.dto.RegistrationInput;
import vn.edu.ptit.quizpulse.auth.service.AuthService;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;

    // guest hay da login --> csrf token can gui tiep theo
    @GetMapping("/session")
    public Map<String, Object> session(HttpServletRequest request, HttpServletResponse response, CsrfToken csrf) {
        return auth.session(request, response, csrf);
    }

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody RegistrationInput credentials, HttpServletRequest request,
            HttpServletResponse response) {
        return auth.register(credentials, request, response);
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Credentials credentials, HttpServletRequest request,
            HttpServletResponse response) {
        return auth.login(credentials, request, response);
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpServletRequest request) {
        return auth.logout(request);
    }
}
