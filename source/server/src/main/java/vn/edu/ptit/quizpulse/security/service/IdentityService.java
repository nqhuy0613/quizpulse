package vn.edu.ptit.quizpulse.security.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import vn.edu.ptit.quizpulse.api.ApiException;
import vn.edu.ptit.quizpulse.security.model.AccountPrincipal;
import vn.edu.ptit.quizpulse.security.model.ClientIdentity;

@Service
public class IdentityService {
    private final GuestRegistry guests;
    public IdentityService(GuestRegistry guests) { this.guests = guests; }

    public ClientIdentity current(HttpServletRequest request, HttpServletResponse response) {
        AccountPrincipal user = currentUser();
        if (user != null) {
            return ClientIdentity.user(user.id());
        }
        return ClientIdentity.guest(guests.ensure(request, response));
    }

    /** During the WebSocket handshake never issue new guest cookies. A REST visit must come first. */
    public ClientIdentity existing(HttpServletRequest request) {
        AccountPrincipal user = currentUser();
        if (user != null) {
            return ClientIdentity.user(user.id());
        }
        return existingGuest(request);
    }

    public ClientIdentity existingGuest(HttpServletRequest request) {
        String guestId = guests.lookup(request);
        return guestId == null ? null : ClientIdentity.guest(guestId);
    }

    public AccountPrincipal currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        // kiem tra khac null va la doi tuong kieu account principal(tranh dang anonymous)
        return authentication != null && authentication.getPrincipal() instanceof AccountPrincipal user ? user : null;
    }

    public AccountPrincipal requireUser() {
        AccountPrincipal user = currentUser();
        if (user != null) return user;
        throw ApiException.forbidden("Vui lòng đăng nhập để tiếp tục.");
    }
}
