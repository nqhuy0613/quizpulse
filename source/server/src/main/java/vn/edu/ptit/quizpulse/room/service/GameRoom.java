package vn.edu.ptit.quizpulse.room.service;

import java.util.*;
import java.util.concurrent.ScheduledFuture;
import vn.edu.ptit.quizpulse.catalog.model.QuizQuestion;
import vn.edu.ptit.quizpulse.security.model.ClientIdentity;

/** One in-memory, server-authoritative match. All mutations happen under synchronized(room). */
final class GameRoom {
    enum Phase { LOBBY, COUNTDOWN, QUESTION_OPEN, ANSWER_REVEAL, LEADERBOARD, FINISHED, CLOSED }

    static final class Player {
        final String id;
        final String token;
        final String nickname;
        final ClientIdentity identity;
        boolean active = true;
        long offlineAt;
        final Set<String> sessions = new HashSet<>();
        boolean ready;
        int score;
        int correctCount;
        int answeredCount;

        Player(String nickname, boolean ready, ClientIdentity identity) {
            this.identity = identity;
            this.id = UUID.randomUUID().toString();
            this.token = UUID.randomUUID().toString() + UUID.randomUUID();
            this.nickname = nickname;
            this.ready = ready;
        }

        boolean online() { return !sessions.isEmpty(); }
    }

    record Submission(String playerId, String roundId, String requestId, int selectedOption,
                      long receivedAt, long responseMs) { }

    record ArchivedAnswer(String playerId, int questionNumber, int selectedOption,
                          int correctOption, boolean correct, int points, long responseMs,
                          long submittedAt) { }

    final String code;
    final long quizSetId;
    final String quizTitle;
    final int secondsPerQuestion;
    final List<QuizQuestion> questions;
    final Map<String, Player> players = new LinkedHashMap<>();
    final Map<String, Submission> submissions = new LinkedHashMap<>();
    final List<ArchivedAnswer> answerHistory = new ArrayList<>();
    String hostId;
    final long createdAt = System.currentTimeMillis();

    Phase phase = Phase.LOBBY;
    int questionIndex = -1;
    String roundId;
    long openedAt;
    long deadlineAt;
    long startedAt;
    long finishedAt;
    long lastActivity = System.currentTimeMillis();
    long version;
    Long historyId;
    ScheduledFuture<?> pendingTimer;

    GameRoom(String code, long quizSetId, String quizTitle, int secondsPerQuestion,
             List<QuizQuestion> questions, Player host) {
        this.code = code;
        this.quizSetId = quizSetId;
        this.quizTitle = quizTitle;
        this.secondsPerQuestion = secondsPerQuestion;
        this.questions = List.copyOf(questions);
        this.hostId = host.id;
        this.players.put(host.id, host);
    }

    QuizQuestion currentQuestion() {
        return questionIndex >= 0 && questionIndex < questions.size() ? questions.get(questionIndex) : null;
    }

    void cancelTimer() {
        if (pendingTimer != null) pendingTimer.cancel(false);
        pendingTimer = null;
    }
}
