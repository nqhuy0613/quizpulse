package vn.edu.ptit.quizpulse.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** A guest is shared by tabs via an HttpOnly session cookie, and expires after all sockets go offline. */
@Service
public class GuestRegistry {
    public static final String COOKIE_NAME = "QP_GUEST";
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Entry> entries = new ConcurrentHashMap<>();
    private final long graceMs;

    private static final class Entry {
        final Set<String> sockets = ConcurrentHashMap.newKeySet();
        final long createdAt = System.currentTimeMillis();
        volatile long offlineAt;
        volatile boolean hasConnected;
    }

    public GuestRegistry(@Value("${quizpulse.guest.disconnect-grace-seconds:15}") long seconds) {
        this.graceMs = TimeUnit.SECONDS.toMillis(seconds);
    }

    public String lookup(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie cookie : cookies) {
            if (COOKIE_NAME.equals(cookie.getName()) && valid(cookie.getValue())) return cookie.getValue();
        }
        return null;
    }

    public String ensure(HttpServletRequest request, HttpServletResponse response) {
        String existing = lookup(request);
        if (existing != null) return existing;
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String id = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        entries.put(id, new Entry());
        // Session cookie: no Max-Age, but browsers can restore session cookies.
        response.addHeader("Set-Cookie", COOKIE_NAME + "=" + id + "; Path=/; HttpOnly; SameSite=Lax" +
            (request.isSecure() ? "; Secure" : ""));
        return id;
    }

    public boolean valid(String guestId) {
        Entry entry = entries.get(guestId);
        if (entry == null) return false;
        if (entry.hasConnected && entry.sockets.isEmpty()
                && System.currentTimeMillis() - entry.offlineAt > graceMs) {
            entries.remove(guestId, entry);
            return false;
        }
        return true;
    }

    public void connected(String guestId, String socketId) {
        Entry entry = entries.get(guestId);
        if (entry != null && valid(guestId)) {
            entry.hasConnected = true;
            entry.sockets.add(socketId);
            entry.offlineAt = 0;
        }
    }

    public void disconnected(String guestId, String socketId) {
        Entry entry = entries.get(guestId);
        if (entry != null && entry.sockets.remove(socketId) && entry.sockets.isEmpty()) {
            entry.offlineAt = System.currentTimeMillis();
        }
    }

    /** Idle visitors should not accumulate in memory if they never join a game. */
    @Scheduled(fixedDelay = 300_000)
    public void cleanup() {
        long now = System.currentTimeMillis();
        long unusedMax = TimeUnit.MINUTES.toMillis(30);
        entries.entrySet().removeIf(item -> {
            Entry entry = item.getValue();
            return entry.sockets.isEmpty() &&
                (entry.hasConnected ? now - entry.offlineAt > graceMs
                    : now - entry.createdAt > unusedMax);
        });
    }

    public void invalidate(String guestId) { entries.remove(guestId); }
}
