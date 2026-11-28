package vn.edu.ptit.quizpulse.room;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import vn.edu.ptit.quizpulse.security.model.ClientIdentity;
import vn.edu.ptit.quizpulse.security.service.GuestRegistry;

@Service
public class RoomService {
    private final Map<String, GameRoom> rooms = new ConcurrentHashMap<>();
    private final GuestRegistry guests;

    public RoomService(GuestRegistry guests) {
        this.guests = guests;
    }

    public record JoinReceipt(String roomCode, String playerId, String playerToken,
                              String nickname, boolean host) { }

    public Optional<JoinReceipt> current(ClientIdentity identity) {
        for (GameRoom room : rooms.values()) {
            synchronized (room) {
                for (GameRoom.Player player : room.players.values()) {
                    if (player.active && player.identity.equals(identity)
                            && (guests == null || identity.kind() != ClientIdentity.Kind.GUEST
                                || guests.valid(identity.key()))) {
                        return Optional.of(receipt(room, player));
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static JoinReceipt receipt(GameRoom room, GameRoom.Player player) {
        return new JoinReceipt(room.code, player.id, player.token,
            player.nickname, room.hostId.equals(player.id));
    }
}
