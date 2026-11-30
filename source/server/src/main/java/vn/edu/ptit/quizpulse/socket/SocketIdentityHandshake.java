package vn.edu.ptit.quizpulse.socket;

import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import vn.edu.ptit.quizpulse.security.model.ClientIdentity;
import vn.edu.ptit.quizpulse.security.service.IdentityService;

@Component
@RequiredArgsConstructor
public class SocketIdentityHandshake implements HandshakeInterceptor {
    public static final String IDENTITY = "quizIdentity";
    private final IdentityService identities;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
            WebSocketHandler handler, Map<String, Object> attributes) {
        if (!(request instanceof ServletServerHttpRequest servlet)) return false;
        // xac dinh identity truoc /ws
        ClientIdentity identity = identities.existing(servlet.getServletRequest());
        if (identity == null) return false;
        attributes.put(IDENTITY, identity);
        return true;
    }
    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
            WebSocketHandler handler, Exception error) { }
}
