package vn.edu.ptit.quizpulse.room.service;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import vn.edu.ptit.quizpulse.catalog.model.QuizQuestion;
import vn.edu.ptit.quizpulse.catalog.model.QuizSet;
import vn.edu.ptit.quizpulse.catalog.service.CatalogService;
import vn.edu.ptit.quizpulse.room.dto.CreateRoomInput;
import vn.edu.ptit.quizpulse.room.dto.JoinRoomInput;
import vn.edu.ptit.quizpulse.security.model.ClientIdentity;
import vn.edu.ptit.quizpulse.security.service.GuestRegistry;
import vn.edu.ptit.quizpulse.security.service.IdentityService;
import vn.edu.ptit.quizpulse.security.service.SimpleRateLimiter;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RoomServiceTest {
    @Test
    void closingRoomUnregistersEachGuestSocketWithoutWaitingForDisconnectEvents() {
        var guests = mock(GuestRegistry.class);
        var catalog = mock(CatalogService.class);
        var identities = mock(IdentityService.class);
        var rooms = new RoomService(guests, catalog, new RoomStateFactory(),
                mock(SimpMessagingTemplate.class), identities, mock(SimpleRateLimiter.class),
                mock(GameEngine.class), mock(ThreadPoolTaskScheduler.class));
        var host = ClientIdentity.user(1);
        var guest = ClientIdentity.guest("guest-1");
        var hostRequest = new MockHttpServletRequest();
        var guestRequest = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();
        when(identities.current(hostRequest, response)).thenReturn(host);
        when(identities.current(guestRequest, response)).thenReturn(guest);
        when(guests.valid(guest.key())).thenReturn(true);
        when(catalog.getSet(1)).thenReturn(new QuizSet(1, "Quiz", "", "Test", 10, true, 1));
        when(catalog.questions(1)).thenReturn(List.of(
                new QuizQuestion(1, 1, 1, "Question", List.of("A", "B", "C", "D"), 0, "EASY")));

        var room = rooms.create(new CreateRoomInput("Host", 1L), hostRequest, response);
        var joined = rooms.join(room.roomCode(), new JoinRoomInput("Guest"), guestRequest, response);
        rooms.attach(room.roomCode(), joined.playerToken(), "tab-1", guest);
        rooms.attach(room.roomCode(), joined.playerToken(), "tab-2", guest);

        rooms.close(room.roomCode(), room.playerToken(), host);

        verify(guests).disconnected(guest.key(), "tab-1");
        verify(guests).disconnected(guest.key(), "tab-2");
        assertTrue(rooms.current(guest).isEmpty());
    }
}
