package vn.edu.ptit.quizpulse.history.repository.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.sql.Timestamp;

@Entity
@Table(name = "game_answers")
public class MatchAnswerEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "game_session_id", nullable = false)
    private long gameSessionId;

    @Column(name = "player_id", nullable = false)
    private String playerId;

    @Column(name = "question_number", nullable = false)
    private int questionNumber;

    @Column(name = "selected_option", nullable = false)
    private int selectedOption;

    @Column(name = "correct_option", nullable = false)
    private int correctOption;

    @Column(name = "is_correct", nullable = false)
    private boolean correct;

    @Column(name = "earned_points", nullable = false)
    private int points;

    @Column(name = "response_ms", nullable = false)
    private long responseMs;

    @Column(name = "submitted_at", nullable = false)
    private Timestamp submittedAt;

    protected MatchAnswerEntity() { }

    public MatchAnswerEntity(long gameSessionId, String playerId, int questionNumber, int selectedOption,
            int correctOption, boolean correct, int points, long responseMs, Timestamp submittedAt) {
        this.gameSessionId = gameSessionId;
        this.playerId = playerId;
        this.questionNumber = questionNumber;
        this.selectedOption = selectedOption;
        this.correctOption = correctOption;
        this.correct = correct;
        this.points = points;
        this.responseMs = responseMs;
        this.submittedAt = submittedAt;
    }
}
