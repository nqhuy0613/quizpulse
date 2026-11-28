package vn.edu.ptit.quizpulse.catalog.repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Objects;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.quizpulse.api.ApiException;
import vn.edu.ptit.quizpulse.catalog.dto.QuestionInput;
import vn.edu.ptit.quizpulse.catalog.dto.QuizSetInput;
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

    public List<QuizSet> allSets() {
        return jdbc.query(SET_QUERY + " ORDER BY s.id DESC", SET_MAPPER);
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

    @Transactional
    public QuizSet createSet(QuizSetInput input) {
        var checked = input;
        GeneratedKeyHolder key = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement("""
                INSERT INTO quiz_sets(title,description,category,seconds_per_question,published)
                VALUES(?,?,?,?,?)""", Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, checked.title());
            ps.setString(2, checked.description());
            ps.setString(3, checked.category());
            ps.setInt(4, checked.secondsPerQuestion());
            ps.setBoolean(5, checked.published());
            return ps;
        }, key);
        return getSet(Objects.requireNonNull(key.getKey()).longValue());
    }

    @Transactional
    public QuizSet updateSet(long id, QuizSetInput input) {
        getSet(id);
        var checked = input;
        jdbc.update("""
           UPDATE quiz_sets SET title=?,description=?,category=?,seconds_per_question=?,published=?
           WHERE id=?""", checked.title(), checked.description(), checked.category(),
                checked.secondsPerQuestion(), checked.published(), id);
        return getSet(id);
    }

    @Transactional
    public void deleteSet(long id) {
        if (jdbc.update("DELETE FROM quiz_sets WHERE id=?", id) == 0) {
            throw ApiException.notFound("Không tìm thấy bộ câu hỏi.");
        }
    }

    @Transactional
    public QuizQuestion createQuestion(long setId, QuestionInput input) {
        getSet(setId);
        var checked = input;
        GeneratedKeyHolder key = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement("""
                INSERT INTO questions(quiz_set_id,position,prompt,option_a,option_b,option_c,option_d,correct_option,difficulty)
                VALUES(?,?,?,?,?,?,?,?,?)""", Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, setId);
            setQuestionParams(ps, 2, checked);
            return ps;
        }, key);
        return getQuestion(Objects.requireNonNull(key.getKey()).longValue());
    }

    @Transactional
    public QuizQuestion updateQuestion(long questionId, QuestionInput input) {
        getQuestion(questionId);
        var checked = input;
        jdbc.update("""
           UPDATE questions SET position=?,prompt=?,option_a=?,option_b=?,option_c=?,option_d=?,correct_option=?,difficulty=?
           WHERE id=?""", checked.position(), checked.prompt(), checked.options().get(0),
                checked.options().get(1), checked.options().get(2), checked.options().get(3),
                checked.correctOption(), checked.difficulty(), questionId);
        return getQuestion(questionId);
    }

    @Transactional
    public void deleteQuestion(long id) {
        if (jdbc.update("DELETE FROM questions WHERE id=?", id) == 0) {
            throw ApiException.notFound("Không tìm thấy câu hỏi.");
        }
    }

    private QuizQuestion getQuestion(long id) {
        try {
            return jdbc.queryForObject("SELECT * FROM questions WHERE id=?", QUESTION_MAPPER, id);
        } catch (EmptyResultDataAccessException ex) {
            throw ApiException.notFound("Không tìm thấy câu hỏi.");
        }
    }

    private static void setQuestionParams(PreparedStatement ps, int start, QuestionInput q) throws java.sql.SQLException {
        ps.setInt(start, q.position());
        ps.setString(start + 1, q.prompt());
        for (int i = 0; i < 4; i++) ps.setString(start + 2 + i, q.options().get(i));
        ps.setInt(start + 6, q.correctOption());
        ps.setString(start + 7, q.difficulty());
    }
}
