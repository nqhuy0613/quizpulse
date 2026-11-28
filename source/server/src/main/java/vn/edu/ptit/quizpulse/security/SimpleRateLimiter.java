package vn.edu.ptit.quizpulse.security;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.edu.ptit.quizpulse.api.ApiException;

/** Small in-memory per-source limit for the localhost demo; not a distributed rate limiter. */
@Component
public class SimpleRateLimiter {
    private static final long WINDOW = TimeUnit.MINUTES.toMillis(1);
    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private static final class Window { long since; int count; Window(long now) { since = now; } }

    public void check(String operation, HttpServletRequest request, int maxPerMinute) {
        // Nginx overwrites X-Real-IP; the backend is not published outside the Compose network.
        String address = request.getHeader("X-Real-IP");
        if (address == null || address.isBlank()) address = request.getRemoteAddr();
        String key = operation + ":" + address;
        long now = System.currentTimeMillis();
        Window window = windows.computeIfAbsent(key, k -> new Window(now));
        synchronized (window) {
            if (now - window.since >= WINDOW) { window.since = now; window.count = 0; }
            if (++window.count > maxPerMinute) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED",
                    "Bạn thao tác quá nhanh. Vui lòng thử lại sau một phút.");
            }
        }
    }

    @Scheduled(fixedDelay = 300_000)
    public void cleanup() {
        long now = System.currentTimeMillis();
        windows.entrySet().removeIf(entry -> now - entry.getValue().since > WINDOW * 3);
    }
}
