package vn.edu.ptit.quizpulse.room.service;

import java.util.UUID;
import org.springframework.stereotype.Service;

/** Applies game phase changes while the caller holds the room lock. */
@Service
class GameEngine {
    void start(GameRoom room, long countdownMs) {
        room.startedAt = System.currentTimeMillis();
        room.phase = GameRoom.Phase.COUNTDOWN;
        room.deadlineAt = room.startedAt + countdownMs;
    }

    boolean openNextQuestion(GameRoom room) {
        if (room.questionIndex + 1 >= room.questions.size()) {
            finish(room);
            return false;
        }
        room.questionIndex++;
        room.submissions.clear();
        room.phase = GameRoom.Phase.QUESTION_OPEN;
        room.roundId = UUID.randomUUID().toString();
        room.openedAt = System.currentTimeMillis();
        room.deadlineAt = room.openedAt + room.secondsPerQuestion * 1_000L;
        return true;
    }

    void reveal(GameRoom room, long revealDurationMs) {
        if (room.currentQuestion() == null) return;
        room.phase = GameRoom.Phase.ANSWER_REVEAL;
        room.deadlineAt = System.currentTimeMillis() + revealDurationMs;
    }

    void showLeaderboard(GameRoom room, long leaderboardDurationMs) {
        room.phase = GameRoom.Phase.LEADERBOARD;
        room.deadlineAt = System.currentTimeMillis() + leaderboardDurationMs;
    }

    private void finish(GameRoom room) {
        room.phase = GameRoom.Phase.FINISHED;
        room.finishedAt = System.currentTimeMillis();
        room.deadlineAt = 0;
    }
}
