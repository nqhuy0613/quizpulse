package vn.edu.ptit.quizpulse.room.service;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import vn.edu.ptit.quizpulse.catalog.model.QuizQuestion;
import vn.edu.ptit.quizpulse.history.dto.MatchArchiveData;
import vn.edu.ptit.quizpulse.history.service.MatchArchiveService;

/** Applies game phase changes while the caller holds the room lock. */
@Service
@Slf4j
@RequiredArgsConstructor
class GameEngine {
    private final MatchArchiveService archive;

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
        QuizQuestion question = room.currentQuestion();
        if (question == null) return;
        long allowed = room.secondsPerQuestion * 1_000L;
        for (GameRoom.Submission submission : room.submissions.values()) {
            GameRoom.Player player = room.players.get(submission.playerId());
            if (player == null) continue;
            boolean correct = submission.selectedOption() == question.correctOption();
            int points = ScoreCalculator.points(correct, submission.responseMs(), allowed);
            player.score += points;
            player.answeredCount++;
            if (correct) player.correctCount++;
            room.answerHistory.add(new GameRoom.ArchivedAnswer(player.id, room.questionIndex + 1,
                submission.selectedOption(), question.correctOption(), correct,
                points, submission.responseMs(), submission.receivedAt()));
        }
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
        retryArchive(room);
    }

    boolean retryArchive(GameRoom room) {
        if (room.historyId != null) return true;
        try {
            var players = room.players.values().stream()
                    .map(p -> new MatchArchiveData.Player(p.id, p.nickname, p.score, p.correctCount,
                            p.answeredCount, p.identity.accountId()))
                    .toList();
            var answers = room.answerHistory.stream()
                    .map(a -> new MatchArchiveData.Answer(a.playerId(), a.questionNumber(), a.selectedOption(),
                            a.correctOption(), a.correct(), a.points(), a.responseMs(), a.submittedAt()))
                    .toList();
            room.historyId = archive.archive(new MatchArchiveData(room.code, room.quizSetId, room.quizTitle,
                    room.questions.size(), room.startedAt, room.finishedAt, players, answers));
            return true;
        } catch (RuntimeException ex) {
            log.warn("Could not save result of room {} yet; will retry", room.code, ex);
            return false;
        }
    }
}
