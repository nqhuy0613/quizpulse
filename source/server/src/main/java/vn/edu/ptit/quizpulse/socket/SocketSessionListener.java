package vn.edu.ptit.quizpulse.socket;

import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

@Component
@RequiredArgsConstructor
public class SocketSessionListener {
    private final SocketAuthInterceptor auth;

    // xu ly luc ngat ket noi
    @EventListener
    public void onDisconnect(SessionDisconnectEvent event) {
        auth.disconnected(event.getSessionId());
    }
}
