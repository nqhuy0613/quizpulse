package vn.edu.ptit.quizpulse.catalog.repository;

import java.util.List;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.quizpulse.api.ApiException;
import vn.edu.ptit.quizpulse.catalog.model.QuizQuestion;
import vn.edu.ptit.quizpulse.catalog.model.QuizSet;

@Repository
public class CatalogRepository {
    private final JdbcTemplate jdbc;

    private static final String SET_QUERY = """
        SELECT s.id, s.title, s.description, s.category, s.seconds_per_question, s.published,
          (SELECT COUNT(*) FROM questions q WHERE q.quiz_set_id=s.id) AS question_count
        FROM quiz_sets s
        """;

    private static final RowMapper<QuizSet> SET_MAPPER = (rs, n) -> new QuizSet(
            rs.getLong("id"), rs.getString("title"), rs.getString("description"),
            rs.getString("category"), rs.getInt("seconds_per_question"),
            rs.getBoolean("published"), rs.getInt("question_count"));

    private static final RowMapper<QuizQuestion> QUESTION_MAPPER = (rs, n) -> new QuizQuestion(
            rs.getLong("id"), rs.getLong("quiz_set_id"), rs.getInt("position"),
            rs.getString("prompt"), List.of(rs.getString("option_a"), rs.getString("option_b"),
                    rs.getString("option_c"), rs.getString("option_d")),
            rs.getInt("correct_option"), rs.getString("difficulty"));

    public CatalogRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public List<QuizSet> publicSets() {
        return jdbc.query(SET_QUERY + " WHERE s.published=TRUE ORDER BY s.id DESC", SET_MAPPER);
    }

    public QuizSet getSet(long id) {
        try {
            return jdbc.queryForObject(SET_QUERY + " WHERE s.id=?", SET_MAPPER, id);
        } catch (EmptyResultDataAccessException ex) {
            throw ApiException.notFound("Không tìm thấy bộ câu hỏi.");
        }
    }

    public List<QuizQuestion> questions(long setId) {
        getSet(setId);
        return jdbc.query("SELECT * FROM questions WHERE quiz_set_id=? ORDER BY position ASC, id ASC",
                QUESTION_MAPPER, setId);
    }
}
