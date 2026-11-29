package vn.edu.ptit.quizpulse.catalog.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.ptit.quizpulse.catalog.repository.entity.QuestionEntity;

interface QuestionJpaRepository extends JpaRepository<QuestionEntity, Long> {
    List<QuestionEntity> findByQuizSetIdOrderByPositionAscIdAsc(long quizSetId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from QuestionEntity q where q.id = :id")
    Optional<QuestionEntity> findForUpdate(@Param("id") long id);

    @Modifying
    @Query("delete from QuestionEntity q where q.id = :id")
    int deleteMatchingId(@Param("id") long id);
}
