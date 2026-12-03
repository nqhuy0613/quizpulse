package vn.edu.ptit.quizpulse.room.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.stereotype.Service;
import vn.edu.ptit.quizpulse.api.ApiException;
import vn.edu.ptit.quizpulse.catalog.model.QuizQuestion;
import vn.edu.ptit.quizpulse.catalog.model.QuizSet;
import vn.edu.ptit.quizpulse.catalog.service.CatalogService;
import vn.edu.ptit.quizpulse.room.dto.AnswerAck;
import vn.edu.ptit.quizpulse.room.dto.AnswerCommand;
import vn.edu.ptit.quizpulse.room.dto.CreateRoomInput;
import vn.edu.ptit.quizpulse.room.dto.JoinReceipt;
import vn.edu.ptit.quizpulse.room.dto.JoinRoomInput;
import vn.edu.ptit.quizpulse.security.model.ClientIdentity;
import vn.edu.ptit.quizpulse.security.service.GuestRegistry;
import vn.edu.ptit.quizpulse.security.service.IdentityService;
import vn.edu.ptit.quizpulse.security.service.SimpleRateLimiter;

@Service
public class RoomService {
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int MAX_PLAYERS = 12;
    private static final long COUNTDOWN_MS = 3_000;
    private static final long REVEAL_MS = 3_000;
    private static final long LEADERBOARD_MS = 4_000;
    private static final long OFFLINE_GRACE_MS = 15_000L;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, GameRoom> rooms = new ConcurrentHashMap<>();
    private final GuestRegistry guests;
    private final CatalogService catalog;
    private final RoomStateFactory stateFactory;
    private final SimpMessagingTemplate messaging;
    private final IdentityService identities;
    private final SimpleRateLimiter rateLimiter;
    private final GameEngine engine;
    private final ThreadPoolTaskScheduler scheduler;

    public RoomService(GuestRegistry guests, CatalogService catalog, RoomStateFactory stateFactory,
            SimpMessagingTemplate messaging, IdentityService identities, SimpleRateLimiter rateLimiter,
            GameEngine engine, @Qualifier("gameScheduler") ThreadPoolTaskScheduler scheduler) {
        this.guests = guests;
        this.catalog = catalog;
        this.stateFactory = stateFactory;
        this.messaging = messaging;
        this.identities = identities;
        this.rateLimiter = rateLimiter;
        this.engine = engine;
        this.scheduler = scheduler;
    }

    public JoinReceipt create(CreateRoomInput input, HttpServletRequest request, HttpServletResponse response) {
        rateLimiter.check("create-room", request, 12);
        return create(input.nickname(), input.quizSetId(), identities.current(request, response));
    }

    private synchronized JoinReceipt create(String nickname, long quizSetId, ClientIdentity identity) {
        if (identity.kind() != ClientIdentity.Kind.USER)
            throw ApiException.forbidden("Chỉ tài khoản đã đăng nhập mới được tạo phòng.");
        ensureNoOtherRoom(identity);
        nickname = validNickname(nickname);
        QuizSet quiz = catalog.getSet(quizSetId);
        if (!quiz.published()) throw ApiException.bad("QUIZ_UNAVAILABLE", "Bộ câu hỏi chưa được xuất bản.");
        List<QuizQuestion> questions = catalog.questions(quizSetId);
        if (questions.isEmpty()) throw ApiException.bad("QUIZ_EMPTY", "Bộ câu hỏi chưa có câu hỏi nào.");
        GameRoom.Player host = new GameRoom.Player(nickname, true, identity);
        GameRoom room;
        do {
            room = new GameRoom(randomCode(), quiz.id(), quiz.title(), quiz.secondsPerQuestion(), questions, host);
        } while (rooms.putIfAbsent(room.code, room) != null);
        return new JoinReceipt(room.code, host.id, host.token, host.nickname, true);
    }

    public JoinReceipt join(String code, JoinRoomInput input, HttpServletRequest request, HttpServletResponse response) {
        rateLimiter.check("join-room", request, 30);
        return join(code, input.nickname(), identities.current(request, response));
    }

    private synchronized JoinReceipt join(String code, String nickname, ClientIdentity identity) {
        GameRoom room = room(code);
        String name = validNickname(nickname);
        synchronized (room) {
            for (GameRoom.Player existing : room.players.values()) {
                if (existing.active && existing.identity.equals(identity)) return receipt(room, existing);
            }
            ensureNoOtherRoom(identity);
            ensure(room.phase == GameRoom.Phase.LOBBY, "Trận đã bắt đầu; không thể tham gia mới.");
            ensure(room.players.size() < MAX_PLAYERS, "Phòng đã đủ 12 người.");
            boolean exists = room.players.values().stream().anyMatch(p -> p.nickname.equalsIgnoreCase(name));
            ensure(!exists, "Biệt danh đã được sử dụng trong phòng.");
            GameRoom.Player player = new GameRoom.Player(name, false, identity);
            room.players.put(player.id, player);
            broadcast(room);
            return new JoinReceipt(room.code, player.id, player.token, player.nickname, false);
        }
    }

    public Map<String, Object> state(String code, String token, ClientIdentity identity) {
        GameRoom room = room(code);
        synchronized (room) {
            GameRoom.Player self = requireToken(room, token, identity);
            Map<String, Object> snapshot = publicState(room);
            Map<String, Object> personal = new LinkedHashMap<>();
            personal.put("playerId", self.id);
            personal.put("nickname", self.nickname);
            personal.put("host", room.hostId.equals(self.id));
            personal.put("answered", room.submissions.containsKey(self.id));
            GameRoom.Submission sub = room.submissions.get(self.id);
            if (sub != null) personal.put("selectedOption", sub.selectedOption());
            snapshot.put("self", personal);
            return snapshot;
        }
    }

    public void setReady(String code, String token, boolean ready, ClientIdentity identity) {
        GameRoom room = room(code);
        synchronized (room) {
            GameRoom.Player self = requireToken(room, token, identity);
            ensure(room.phase == GameRoom.Phase.LOBBY, "Chỉ có thể sẵn sàng trong sảnh chờ.");
            self.ready = room.hostId.equals(self.id) || ready;
            broadcast(room);
        }
    }

    public void start(String code, String token, ClientIdentity identity) {
        GameRoom room = room(code);
        synchronized (room) {
            ensureHost(room, token, identity);
            ensure(room.phase == GameRoom.Phase.LOBBY, "Trận đã bắt đầu.");
            ensure(room.players.size() >= 2, "Cần ít nhất 2 người chơi để bắt đầu.");
            ensure(room.players.values().stream().allMatch(p -> p.ready),
                    "Tất cả người chơi phải bấm Sẵn sàng.");
            engine.start(room, COUNTDOWN_MS);
            broadcast(room);
            schedule(room, COUNTDOWN_MS, GameRoom.Phase.COUNTDOWN, null, () -> openQuestion(room));
        }
    }

    public void kick(String code, String token, String targetId, ClientIdentity identity) {
        GameRoom room = room(code);
        synchronized (room) {
            ensureHost(room, token, identity);
            ensure(room.phase == GameRoom.Phase.LOBBY, "Chỉ có thể mời người chơi rời phòng ở sảnh chờ.");
            ensure(!room.hostId.equals(targetId), "Không thể loại chủ phòng.");
            GameRoom.Player removed = room.players.remove(targetId);
            if (removed == null) throw ApiException.notFound("Không tìm thấy người chơi.");
            messaging.convertAndSendToUser(removed.id, "/queue/acks",
                    Map.of("type", "REMOVED", "message", "Bạn đã được chủ phòng mời ra khỏi phòng."));
            removed.active = false;
            revokeSockets(removed);
            broadcast(room);
        }
    }

    public void leave(String code, String token, ClientIdentity identity) {
        GameRoom room = room(code);
        synchronized (room) {
            GameRoom.Player self = requireToken(room, token, identity);
            if (room.hostId.equals(self.id)) {
                closeRoom(room);
                return;
            }
            // Leave revokes this player's access; disconnect alone does NOT.
            messaging.convertAndSendToUser(self.id, "/queue/acks",
                Map.of("type", "REMOVED", "message", "Bạn đã rời phòng."));
            self.active = false;
            revokeSockets(self);
            if (room.phase == GameRoom.Phase.LOBBY) room.players.remove(self.id);
            broadcast(room);
        }
    }

    public void close(String code, String token, ClientIdentity identity) {
        GameRoom room = room(code);
        synchronized (room) {
            ensureHost(room, token, identity);
            closeRoom(room);
        }
    }

    private void closeRoom(GameRoom room) {
        room.cancelTimer();
        room.phase = GameRoom.Phase.CLOSED;
        for (GameRoom.Player player : room.players.values()) {
            player.active = false;
            revokeSockets(player);
        }
        rooms.remove(room.code, room);
        for (GameRoom.Player player : room.players.values()) {
            messaging.convertAndSendToUser(player.id, "/queue/acks",
                Map.of("type", "ROOM_CLOSED", "message", "Phòng chơi đã được đóng."));
        }
    }

    public String attach(String code, String token, String wsSessionId, ClientIdentity identity) {
        GameRoom room = room(code);
        synchronized (room) {
            GameRoom.Player player = requireToken(room, token, identity);
            player.sessions.add(wsSessionId);
            player.offlineAt = 0;
            if (guests != null && identity.kind() == ClientIdentity.Kind.GUEST)
                guests.connected(identity.key(), wsSessionId);
            broadcast(room);
            return player.id;
        }
    }

    public void detach(String code, String playerId, String wsSessionId) {
        GameRoom room = rooms.get(code);
        if (room == null) return;
        synchronized (room) {
            GameRoom.Player player = room.players.get(playerId);
            if (player != null && player.sessions.remove(wsSessionId)) {
                if (player.sessions.isEmpty()) player.offlineAt = System.currentTimeMillis();
                if (guests != null && player.identity.kind() == ClientIdentity.Kind.GUEST)
                    guests.disconnected(player.identity.key(), wsSessionId);
                broadcast(room);
            }
        }
    }

    public boolean isCurrentPlayer(String code, String playerId) {
        GameRoom room = rooms.get(code);
        if (room == null) return false;
        synchronized (room) { return room.players.containsKey(playerId) && room.players.get(playerId).active; }
    }

    public AnswerAck answer(String code, String playerId, AnswerCommand answer) {
        GameRoom room = room(code);
        synchronized (room) {
            GameRoom.Player player = room.players.get(playerId);
            if (player == null || !player.active || player.sessions.isEmpty()) return rejected(answer, "NOT_IN_ROOM", "Bạn không còn ở trong phòng.");
            if (answer == null || answer.option() == null || answer.option() < 0 || answer.option() > 3
                    || answer.roundId() == null || answer.requestId() == null
                    || answer.requestId().isBlank() || answer.requestId().length() > 100) {
                return rejected(answer, "BAD_ANSWER", "Dữ liệu câu trả lời không hợp lệ.");
            }
            // Repeat submission never changes the accepted option or awards extra points.
            GameRoom.Submission previous = room.submissions.get(playerId);
            if (previous != null && Objects.equals(previous.roundId(), answer.roundId())) {
                return new AnswerAck("ANSWER_ACK", answer.requestId(), true,
                        "ALREADY_SUBMITTED", "Câu trả lời đã được ghi nhận trước đó.", previous.selectedOption());
            }
            if (room.phase != GameRoom.Phase.QUESTION_OPEN || !answer.roundId().equals(room.roundId)) {
                return rejected(answer, "ROUND_CLOSED", "Câu hỏi đã đóng hoặc không còn hợp lệ.");
            }
            long now = System.currentTimeMillis();
            if (now > room.deadlineAt) {
                return rejected(answer, "DEADLINE_PASSED", "Đã hết thời gian trả lời.");
            }
            room.submissions.put(playerId,
                    new GameRoom.Submission(playerId, answer.roundId(), answer.requestId(),
                            answer.option(), now, Math.max(0, now - room.openedAt)));
            broadcast(room);
            return new AnswerAck("ANSWER_ACK", answer.requestId(), true,
                    "ACCEPTED", "Đã ghi nhận đáp án.", answer.option());
        }
    }

    private static AnswerAck rejected(AnswerCommand cmd, String code, String message) {
        return new AnswerAck("ANSWER_ACK", cmd == null ? null : cmd.requestId(), false, code, message, null);
    }

    private void openQuestion(GameRoom room) {
        if (!engine.openNextQuestion(room)) {
            broadcast(room);
            return;
        }
        broadcast(room);
        schedule(room, room.secondsPerQuestion * 1_000L,
                GameRoom.Phase.QUESTION_OPEN, room.roundId, () -> reveal(room));
    }

    private void reveal(GameRoom room) {
        engine.reveal(room, REVEAL_MS);
        broadcast(room);
        schedule(room, REVEAL_MS, GameRoom.Phase.ANSWER_REVEAL, room.roundId,
                () -> leaderboard(room));
    }

    private void leaderboard(GameRoom room) {
        engine.showLeaderboard(room, LEADERBOARD_MS);
        broadcast(room);
        schedule(room, LEADERBOARD_MS, GameRoom.Phase.LEADERBOARD, room.roundId,
                () -> openQuestion(room));
    }

    @Scheduled(fixedDelay = 10_000)
    public void retryPendingArchives() {
        for (GameRoom room : rooms.values()) {
            synchronized (room) {
                if (room.phase == GameRoom.Phase.FINISHED && room.historyId == null
                        && engine.retryArchive(room)) broadcast(room);
            }
        }
    }

    private void schedule(GameRoom room, long delayMs, GameRoom.Phase expected,
            String expectedRound, Runnable transition) {
        room.cancelTimer();
        room.pendingTimer = scheduler.schedule(() -> {
            synchronized (room) {
                if (room.phase == expected && Objects.equals(expectedRound, room.roundId)
                        && rooms.get(room.code) == room) {
                    transition.run();
                }
            }
        }, Instant.ofEpochMilli(System.currentTimeMillis() + delayMs));
    }

    private void broadcast(GameRoom room) {
        room.version++;
        room.lastActivity = System.currentTimeMillis();
        Map<String, Object> event = Map.of("type", "ROOM_STATE", "state", publicState(room));
        for (GameRoom.Player player : room.players.values()) {
            if (player.active) messaging.convertAndSendToUser(player.id, "/queue/room", event);
        }
    }

    private void revokeSockets(GameRoom.Player player) {
        if (guests != null && player.identity.kind() == ClientIdentity.Kind.GUEST) {
            for (String session : player.sessions) guests.disconnected(player.identity.key(), session);
        }
        player.sessions.clear();
        player.offlineAt = System.currentTimeMillis();
    }

    @Scheduled(fixedDelay = 1_000)
    public void expireDisconnectedGuestsAndHost() {
        long now = System.currentTimeMillis();
        for (GameRoom room : rooms.values()) {
            synchronized (room) {
                boolean changed = false;
                for (GameRoom.Player player : new ArrayList<>(room.players.values())) {
                    if (!player.active || player.online()) continue;
                    if (player.identity.kind() == ClientIdentity.Kind.GUEST && guests != null
                            && !guests.valid(player.identity.key())) {
                        player.active = false;
                        if (room.phase == GameRoom.Phase.LOBBY) room.players.remove(player.id);
                        changed = true;
                    }
                }
                GameRoom.Player host = room.players.get(room.hostId);
                if (host != null && (!host.active || (!host.online() && host.offlineAt > 0
                        && now - host.offlineAt > OFFLINE_GRACE_MS))) {
                    Optional<GameRoom.Player> replacement = room.players.values().stream()
                        .filter(p -> p.active && p.online() && p.identity.kind() == ClientIdentity.Kind.USER
                                && !p.id.equals(room.hostId)).findFirst();
                    if (replacement.isPresent()) {
                        room.hostId = replacement.get().id;
                        replacement.get().ready = true;
                        changed = true;
                    } else if (room.phase == GameRoom.Phase.LOBBY) {
                        closeRoom(room);
                        continue;
                    }
                }
                if (changed) broadcast(room);
            }
        }
    }

    private void ensureHost(GameRoom room, String token, ClientIdentity identity) {
        GameRoom.Player caller = requireToken(room, token, identity);
        if (!room.hostId.equals(caller.id)) throw ApiException.forbidden("Chỉ chủ phòng được thực hiện thao tác này.");
    }

    private Map<String, Object> publicState(GameRoom room) {
        return stateFactory.create(room, MAX_PLAYERS);
    }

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

    private void ensureNoOtherRoom(ClientIdentity identity) {
        ensure(current(identity).isEmpty(), "Bạn đang ở trong phòng khác. Hãy rời phòng trước.");
    }

    private GameRoom.Player requireToken(GameRoom room, String token, ClientIdentity identity) {
        if (token != null) {
            for (GameRoom.Player player : room.players.values()) {
                if (player.active && player.token.equals(token)
                    && player.identity.equals(identity)
                    && (guests == null || player.identity.kind() != ClientIdentity.Kind.GUEST
                        || guests.valid(player.identity.key()))) return player;
            }
        }
        throw ApiException.forbidden("Phiên người chơi không hợp lệ. Hãy vào phòng lại.");
    }

    private GameRoom room(String rawCode) {
        String code = rawCode == null ? "" : rawCode.strip().toUpperCase(Locale.ROOT);
        GameRoom room = rooms.get(code);
        if (room == null) throw ApiException.notFound("Không tìm thấy phòng hoặc phòng đã được đóng.");
        return room;
    }

    private String randomCode() {
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 6; i++) code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        return code.toString();
    }

    private static String validNickname(String text) {
        if (text == null || text.isBlank() || text.strip().length() < 2 || text.strip().length() > 20)
            throw ApiException.bad("INVALID_NICKNAME", "Biệt danh cần từ 2 đến 20 ký tự.");
        return text.strip();
    }

    private static void ensure(boolean valid, String message) {
        if (!valid) throw ApiException.conflict(message);
    }

    @Scheduled(fixedDelay = 300_000)
    public void cleanExpired() {
        long now = System.currentTimeMillis();
        for (GameRoom room : rooms.values()) {
            synchronized (room) {
                long ttl = room.phase == GameRoom.Phase.FINISHED ? TimeUnit.HOURS.toMillis(1)
                        : room.phase == GameRoom.Phase.LOBBY ? TimeUnit.HOURS.toMillis(2) : Long.MAX_VALUE;
                if (now - room.lastActivity > ttl) closeRoom(room);
            }
        }
    }
}
