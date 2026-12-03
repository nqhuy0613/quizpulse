package vn.edu.ptit.quizpulse.history.dto;

import java.util.List;

public record MatchArchiveData(String roomCode, long quizSetId, String quizTitle, int questionCount,
                               long startedAt, long finishedAt, List<Player> players, List<Answer> answers) {
    public record Player(String playerId, String nickname, int score, int correctCount,
                         int answeredCount, Long accountId) { }

    public record Answer(String playerId, int questionNumber, int selectedOption, int correctOption,
                         boolean correct, int points, long responseMs, long submittedAt) { }
}
