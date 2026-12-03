package vn.edu.ptit.quizpulse.history.repository;

import java.util.List;
import java.util.Map;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.ptit.quizpulse.history.repository.entity.MatchAnswerEntity;

public interface MatchAnswerRepository extends JpaRepository<MatchAnswerEntity, Long> {
    long countByCorrectTrue();

    @Query(value = """
            SELECT player_id AS playerId,question_number AS questionNumber,
            selected_option AS selectedOption,correct_option AS correctOption,
            is_correct AS correct,earned_points AS points,response_ms AS responseMs
            FROM game_answers WHERE game_session_id=:matchId ORDER BY question_number,player_id
            """, nativeQuery = true)
    List<Map<String, Object>> answers(@Param("matchId") long matchId);
}
