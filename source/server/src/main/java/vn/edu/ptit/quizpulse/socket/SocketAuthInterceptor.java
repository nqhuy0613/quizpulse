package vn.edu.ptit.quizpulse.socket;

import java.security.Principal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;
import vn.edu.ptit.quizpulse.room.service.RoomService;
import vn.edu.ptit.quizpulse.security.model.ClientIdentity;

/** Authenticate at STOMP CONNECT and authorize every SEND/SUBSCRIBE destination. */
@Component
@RequiredArgsConstructor
public class SocketAuthInterceptor implements ChannelInterceptor {
    record Identity(String code, String playerId, ClientIdentity owner) { }
    private final RoomService rooms;
    private final Map<String, Identity> sessions = new ConcurrentHashMap<>();


    // interceptor quyet dinh frame có duoc di tiep khong
    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) return message;
        StompCommand command = accessor.getCommand();
        String sid = accessor.getSessionId();
        if (command == StompCommand.CONNECT) {
            String code = accessor.getFirstNativeHeader("roomCode");
            String token = accessor.getFirstNativeHeader("playerToken");
            if (code == null || token == null || sid == null)
                throw new IllegalArgumentException("Thiếu thông tin xác thực STOMP.");
            code = code.strip().toUpperCase(java.util.Locale.ROOT);
            Object owner = accessor.getSessionAttributes() == null ? null
                    : accessor.getSessionAttributes().get(SocketIdentityHandshake.IDENTITY);
            if (!(owner instanceof ClientIdentity identity))
                throw new IllegalArgumentException("Phiên HTTP không hợp lệ.");
            String playerId = rooms.attach(code, token, sid, identity);
            sessions.put(sid, new Identity(code, playerId, identity));
            String principalId = playerId;
            accessor.setUser((Principal) () -> principalId);
        } else if (command == StompCommand.SUBSCRIBE || command == StompCommand.SEND) {
            Identity identity = sessions.get(sid);
            if (identity == null || !rooms.isCurrentPlayer(identity.code(), identity.playerId())) {
                throw new IllegalArgumentException("Kết nối chưa được xác thực hoặc phiên đã hết hạn.");
            }
            String destination = accessor.getDestination();
            if (command == StompCommand.SUBSCRIBE) {
                if (!("/user/queue/room".equals(destination) || "/user/queue/acks".equals(destination))) {
                    throw new IllegalArgumentException("Không có quyền subscribe destination này.");
                }
            } else if (!("/app/rooms/" + identity.code() + "/answer").equals(destination)) {
                throw new IllegalArgumentException("Không có quyền gửi đến destination này.");
            }
        }
        return message;
    }

    public void disconnected(String sessionId) {
        Identity identity = sessions.remove(sessionId);
        // xoa socket khoi player session
        if (identity != null) rooms.detach(identity.code(), identity.playerId(), sessionId);
    }
}
