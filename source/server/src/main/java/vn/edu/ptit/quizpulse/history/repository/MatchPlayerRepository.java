package vn.edu.ptit.quizpulse.history.repository;

import java.util.List;
import java.util.Map;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.ptit.quizpulse.history.repository.entity.MatchPlayerEntity;

public interface MatchPlayerRepository extends JpaRepository<MatchPlayerEntity, Long> {
    @Query(value = """
            SELECT player_id AS playerId,nickname,score,correct_count AS correctCount,
            answered_count AS answeredCount FROM game_players
            WHERE game_session_id=:matchId ORDER BY score DESC,correct_count DESC,nickname ASC
            """, nativeQuery = true)
    List<Map<String, Object>> participants(@Param("matchId") long matchId);

    boolean existsByGameSessionIdAndAccountId(long gameSessionId, long accountId);

    @Query(value = """
            SELECT gs.id,gs.room_code AS roomCode,gs.quiz_title AS quizTitle,
            gs.question_count AS questionCount,gs.finished_at AS finishedAt,
            gp.nickname,gp.score,gp.correct_count AS correctCount,gp.answered_count AS answeredCount
            FROM game_players gp JOIN game_sessions gs ON gp.game_session_id=gs.id
            WHERE gp.account_id=:accountId ORDER BY gs.finished_at DESC LIMIT 30
            """, nativeQuery = true)
    List<Map<String, Object>> personalRecent(@Param("accountId") long accountId);

    @Query(value = """
            SELECT COUNT(*) AS matches, COALESCE(SUM(score),0) AS totalScore,
            COALESCE(SUM(correct_count),0) AS correctAnswers,
            COALESCE(SUM(answered_count),0) AS answers,
            COALESCE(MAX(score),0) AS bestScore
            FROM game_players WHERE account_id=:accountId
            """, nativeQuery = true)
    Map<String, Object> personalStats(@Param("accountId") long accountId);

    @Query(value = """
            SELECT DATE_FORMAT(gs.finished_at,'%Y-%m-%d') AS day,
            COUNT(*) AS matches,COALESCE(SUM(gp.score),0) AS score
            FROM game_players gp JOIN game_sessions gs ON gp.game_session_id=gs.id
            WHERE gp.account_id=:accountId AND gs.finished_at >= DATE_SUB(NOW(), INTERVAL 14 DAY)
            GROUP BY DATE_FORMAT(gs.finished_at,'%Y-%m-%d') ORDER BY day
            """, nativeQuery = true)
    List<Map<String, Object>> personalDaily(@Param("accountId") long accountId);
}
