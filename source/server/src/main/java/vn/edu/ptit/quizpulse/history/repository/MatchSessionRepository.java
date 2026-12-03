package vn.edu.ptit.quizpulse.history.repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.ptit.quizpulse.history.repository.entity.MatchSessionEntity;

public interface MatchSessionRepository extends JpaRepository<MatchSessionEntity, Long> {
    @Query(value = """
            SELECT gs.id,gs.room_code AS roomCode,gs.quiz_title AS quizTitle,
            gs.question_count AS questionCount,gs.started_at AS startedAt,gs.finished_at AS finishedAt,
            (SELECT COUNT(*) FROM game_players gp WHERE gp.game_session_id=gs.id) AS playerCount,
            (SELECT MAX(gp.score) FROM game_players gp WHERE gp.game_session_id=gs.id) AS topScore
            FROM game_sessions gs ORDER BY gs.finished_at DESC LIMIT 25
            """, nativeQuery = true)
    List<Map<String, Object>> recent();

    @Query(value = """
            SELECT id,room_code AS roomCode,quiz_title AS quizTitle,question_count AS questionCount,
            started_at AS startedAt,finished_at AS finishedAt
            FROM game_sessions WHERE id=:matchId
            """, nativeQuery = true)
    Optional<Map<String, Object>> summary(@Param("matchId") long matchId);

    @Query(value = """
            SELECT DATE_FORMAT(s.finished_at,'%Y-%m-%d') AS day,
            COUNT(DISTINCT s.id) AS matches, COUNT(p.id) AS players
            FROM game_sessions s
            LEFT JOIN game_players p ON p.game_session_id=s.id
            WHERE s.finished_at >= DATE_SUB(NOW(), INTERVAL 14 DAY)
            GROUP BY DATE_FORMAT(s.finished_at,'%Y-%m-%d')
            ORDER BY day
            """, nativeQuery = true)
    List<Map<String, Object>> dailyActivity();
}
