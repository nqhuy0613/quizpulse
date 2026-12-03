package vn.edu.ptit.quizpulse.security.service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import jakarta.servlet.http.Cookie;
import static org.junit.jupiter.api.Assertions.*;

class GuestRegistryTest {
    @Test
    void sameBrowserCookieCanBeUsedByMultipleSocketsAndExpiresWhenBothDisconnect() throws Exception {
        GuestRegistry guests = new GuestRegistry(0);
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        String id = guests.ensure(request, response);
        assertNotNull(response.getHeader("Set-Cookie"));
        assertTrue(response.getHeader("Set-Cookie").contains("HttpOnly"));
        guests.connected(id, "tab-1");
        guests.connected(id, "tab-2");
        guests.disconnected(id, "tab-1");
        assertTrue(guests.valid(id));
        guests.disconnected(id, "tab-2");
        Thread.sleep(4);
        assertFalse(guests.valid(id));
    }

    @Test
    void guestIdentityIsSharedByTabsUsingTheSameCookie() {
        GuestRegistry guests = new GuestRegistry(15);
        MockHttpServletRequest firstTab = new MockHttpServletRequest();
        String initial = guests.ensure(firstTab, new MockHttpServletResponse());
        MockHttpServletRequest secondTab = new MockHttpServletRequest();
        secondTab.setCookies(new Cookie(GuestRegistry.COOKIE_NAME, initial));
        String restored = guests.ensure(secondTab, new MockHttpServletResponse());
        assertEquals(initial, restored);
        guests.connected(initial, "socket-one");
        guests.connected(initial, "socket-two");
        guests.disconnected(initial, "socket-one");
        assertTrue(guests.valid(restored));
    }

    @Test
    void cookieNoLongerRecoversAnExpiredGuest() throws Exception {
        GuestRegistry guests = new GuestRegistry(0);
        String original = guests.ensure(new MockHttpServletRequest(), new MockHttpServletResponse());
        guests.connected(original, "socket");
        guests.disconnected(original, "socket");
        Thread.sleep(5);
        MockHttpServletRequest reopened = new MockHttpServletRequest();
        reopened.setCookies(new Cookie(GuestRegistry.COOKIE_NAME, original));
        MockHttpServletResponse response = new MockHttpServletResponse();
        String replacement = guests.ensure(reopened, response);
        assertNotEquals(original, replacement);
        assertTrue(response.getHeader("Set-Cookie").contains(replacement));
    }

}
