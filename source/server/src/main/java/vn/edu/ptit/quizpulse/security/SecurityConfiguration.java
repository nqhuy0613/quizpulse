package vn.edu.ptit.quizpulse.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.web.savedrequest.NullRequestCache;

@Configuration
@EnableMethodSecurity
public class SecurityConfiguration {
    @Bean public HttpSessionSecurityContextRepository sessionSecurityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean public SecurityFilterChain securityFilterChain(HttpSecurity http,
            HttpSessionSecurityContextRepository repository, ObjectMapper json) throws Exception {
        HttpSessionCsrfTokenRepository csrf = new HttpSessionCsrfTokenRepository();
        csrf.setHeaderName("X-CSRF-TOKEN");
        http.csrf(config -> config.csrfTokenRepository(csrf))
            .securityContext(config -> config.securityContextRepository(repository))
            .requestCache(config -> config.requestCache(new NullRequestCache()))
                // bo cac co che mac dinh cua Spring
            .formLogin(config -> config.disable())
            .httpBasic(config -> config.disable())
            .logout(config -> config.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health", "/actuator/info", "/ws", "/api/auth/**",
                    "/api/quizzes", "/api/time", "/api/rooms/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/me/**").authenticated()
                .anyRequest().denyAll())
            .exceptionHandling(config -> config
                .authenticationEntryPoint((request, response, error) -> {
                    response.setStatus(401);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.setCharacterEncoding("UTF-8");
                    json.writeValue(response.getWriter(), Map.of("code", "LOGIN_REQUIRED", "message", "Cần đăng nhập."));
                })
                .accessDeniedHandler((request, response, error) -> {
                    response.setStatus(403);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.setCharacterEncoding("UTF-8");
                    json.writeValue(response.getWriter(), Map.of("code", "FORBIDDEN", "message", "Bạn không có quyền thực hiện thao tác này hoặc mã CSRF không hợp lệ."));
                }));
        return http.build();
    }
}
