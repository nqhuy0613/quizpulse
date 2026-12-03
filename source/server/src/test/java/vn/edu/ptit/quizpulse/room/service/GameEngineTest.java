package vn.edu.ptit.quizpulse.room.service;

import java.util.List;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.quizpulse.catalog.model.QuizQuestion;
import vn.edu.ptit.quizpulse.history.dto.MatchArchiveData;
import vn.edu.ptit.quizpulse.history.service.MatchArchiveService;
import vn.edu.ptit.quizpulse.security.model.ClientIdentity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GameEngineTest {
    @Test
    void assignsDeadlinesAndOpensEachRoundOnlyOnce() {
        var host = new GameRoom.Player("Host", true, ClientIdentity.user(1));
        var question = new QuizQuestion(1, 1, 1, "Question", List.of("A", "B", "C", "D"), 0, "EASY");
        var room = new GameRoom("ABC234", 1, "Quiz", 5, List.of(question, question), host);
        var archive = mock(MatchArchiveService.class);
        when(archive.archive(any(MatchArchiveData.class))).thenReturn(17L);
        var engine = new GameEngine(archive);

        engine.start(room, 3_000);
        assertEquals(GameRoom.Phase.COUNTDOWN, room.phase);
        assertEquals(room.startedAt + 3_000, room.deadlineAt);

        assertTrue(engine.openNextQuestion(room));
        String firstRound = room.roundId;
        assertEquals(GameRoom.Phase.QUESTION_OPEN, room.phase);
        assertEquals(room.openedAt + 5_000, room.deadlineAt);
        room.submissions.put(host.id, new GameRoom.Submission(host.id, firstRound, "request", 0, room.openedAt, 0));

        engine.reveal(room, 3_000);
        assertEquals(GameRoom.Phase.ANSWER_REVEAL, room.phase);
        assertEquals(1_000, host.score);
        assertEquals(1, host.correctCount);
        assertEquals(1, host.answeredCount);
        engine.showLeaderboard(room, 4_000);
        assertEquals(GameRoom.Phase.LEADERBOARD, room.phase);

        assertTrue(engine.openNextQuestion(room));
        assertNotEquals(firstRound, room.roundId);
        assertTrue(room.submissions.isEmpty());
        assertEquals(1, room.questionIndex);

        engine.reveal(room, 3_000);
        engine.showLeaderboard(room, 4_000);
        assertFalse(engine.openNextQuestion(room));
        assertEquals(GameRoom.Phase.FINISHED, room.phase);
        assertEquals(0, room.deadlineAt);
        assertEquals(1, room.answerHistory.size());
        assertEquals(1_000, host.score);
        assertEquals(17L, room.historyId);
        assertTrue(engine.retryArchive(room));
        verify(archive).archive(any(MatchArchiveData.class));
    }

    @Test
    void awardsSpeedBonusOnlyForCorrectAnswers() {
        assertEquals(800, ScoreCalculator.points(true, 2_500, 5_000));
        assertEquals(600, ScoreCalculator.points(true, 5_000, 5_000));
        assertEquals(0, ScoreCalculator.points(false, 0, 5_000));
    }
}
