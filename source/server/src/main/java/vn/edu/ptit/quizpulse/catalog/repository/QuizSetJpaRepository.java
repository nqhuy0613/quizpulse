package vn.edu.ptit.quizpulse.catalog.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.ptit.quizpulse.catalog.model.QuizSet;
import vn.edu.ptit.quizpulse.catalog.repository.entity.QuizSetEntity;

interface QuizSetJpaRepository extends JpaRepository<QuizSetEntity, Long> {
    String SUMMARY_QUERY = """
            select new vn.edu.ptit.quizpulse.catalog.model.QuizSet(
                s.id, s.title, s.description, s.category, s.secondsPerQuestion, s.published,
                cast((select count(q.id) from QuestionEntity q where q.quizSetId = s.id) as Integer))
            from QuizSetEntity s
            """;

    @Query(SUMMARY_QUERY + "where s.published = true order by s.id desc")
    List<QuizSet> findPublishedSummaries();

    @Query(SUMMARY_QUERY + "order by s.id desc")
    List<QuizSet> findAllSummaries();

    @Query(SUMMARY_QUERY + "where s.id = :id")
    Optional<QuizSet> findSummaryById(@Param("id") long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from QuizSetEntity s where s.id = :id")
    Optional<QuizSetEntity> findForUpdate(@Param("id") long id);

    @Modifying
    @Query("delete from QuizSetEntity s where s.id = :id")
    int deleteMatchingId(@Param("id") long id);
}
