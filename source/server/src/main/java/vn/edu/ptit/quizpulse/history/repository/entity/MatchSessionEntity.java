package vn.edu.ptit.quizpulse.history.repository.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.sql.Timestamp;
import lombok.Getter;

@Entity
@Table(name = "game_sessions")
public class MatchSessionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Getter
    private Long id;

    @Column(name = "room_code", nullable = false)
    private String roomCode;

    @Column(name = "quiz_set_id", nullable = false)
    private long quizSetId;

    @Column(name = "quiz_title", nullable = false)
    private String quizTitle;

    @Column(name = "question_count", nullable = false)
    private int questionCount;

    @Column(name = "started_at", nullable = false)
    private Timestamp startedAt;

    @Column(name = "finished_at", nullable = false)
    private Timestamp finishedAt;

    protected MatchSessionEntity() { }

    public MatchSessionEntity(String roomCode, long quizSetId, String quizTitle, int questionCount, Timestamp startedAt,
            Timestamp finishedAt) {
        this.roomCode = roomCode;
        this.quizSetId = quizSetId;
        this.quizTitle = quizTitle;
        this.questionCount = questionCount;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
    }
}
