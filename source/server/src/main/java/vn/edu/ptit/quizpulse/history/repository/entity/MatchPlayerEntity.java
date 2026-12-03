package vn.edu.ptit.quizpulse.history.repository.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "game_players")
public class MatchPlayerEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "game_session_id", nullable = false)
    private long gameSessionId;

    @Column(name = "player_id", nullable = false)
    private String playerId;

    @Column(nullable = false)
    private String nickname;

    @Column(nullable = false)
    private int score;

    @Column(name = "correct_count", nullable = false)
    private int correctCount;

    @Column(name = "answered_count", nullable = false)
    private int answeredCount;

    @Column(name = "account_id", nullable = true)
    private Long accountId;

    protected MatchPlayerEntity() { }

    public MatchPlayerEntity(long gameSessionId, String playerId, String nickname, int score, int correctCount,
            int answeredCount, Long accountId) {
        this.gameSessionId = gameSessionId;
        this.playerId = playerId;
        this.nickname = nickname;
        this.score = score;
        this.correctCount = correctCount;
        this.answeredCount = answeredCount;
        this.accountId = accountId;
    }
}
