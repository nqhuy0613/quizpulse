package vn.edu.ptit.quizpulse.catalog.repository;

import java.util.List;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.quizpulse.api.ApiException;
import vn.edu.ptit.quizpulse.catalog.dto.QuestionInput;
import vn.edu.ptit.quizpulse.catalog.dto.QuizSetInput;
import vn.edu.ptit.quizpulse.catalog.model.QuizQuestion;
import vn.edu.ptit.quizpulse.catalog.model.QuizSet;
import vn.edu.ptit.quizpulse.catalog.repository.entity.QuestionEntity;
import vn.edu.ptit.quizpulse.catalog.repository.entity.QuizSetEntity;

@Repository
public class CatalogRepository {
    private final QuizSetJpaRepository sets;
    private final QuestionJpaRepository questions;

    public CatalogRepository(QuizSetJpaRepository sets, QuestionJpaRepository questions) {
        this.sets = sets;
        this.questions = questions;
    }

    public List<QuizSet> publicSets() {
        return sets.findPublishedSummaries();
    }

    public List<QuizSet> allSets() {
        return sets.findAllSummaries();
    }

    public QuizSet getSet(long id) {
        return sets.findSummaryById(id).orElseThrow(CatalogRepository::setNotFound);
    }

    public List<QuizQuestion> questions(long setId) {
        requireSet(setId);
        return questions.findByQuizSetIdOrderByPositionAscIdAsc(setId).stream()
                .map(QuestionEntity::toQuizQuestion)
                .toList();
    }

    @Transactional
    public QuizSet createSet(QuizSetInput input) {
        QuizSetEntity set = sets.saveAndFlush(new QuizSetEntity(input));
        return getSet(set.getId());
    }

    @Transactional
    public QuizSet updateSet(long id, QuizSetInput input) {
        QuizSetEntity set = sets.findForUpdate(id).orElseThrow(CatalogRepository::setNotFound);
        set.update(input);
        sets.flush();
        return getSet(id);
    }

    @Transactional
    public void deleteSet(long id) {
        if (sets.deleteMatchingId(id) == 0) {
            throw setNotFound();
        }
    }

    @Transactional
    public QuizQuestion createQuestion(long setId, QuestionInput input) {
        requireSet(setId);
        return questions.saveAndFlush(new QuestionEntity(setId, input)).toQuizQuestion();
    }

    @Transactional
    public QuizQuestion updateQuestion(long questionId, QuestionInput input) {
        QuestionEntity question = questions.findForUpdate(questionId)
                .orElseThrow(CatalogRepository::questionNotFound);
        question.update(input);
        questions.flush();
        return question.toQuizQuestion();
    }

    @Transactional
    public void deleteQuestion(long id) {
        if (questions.deleteMatchingId(id) == 0) {
            throw questionNotFound();
        }
    }

    private void requireSet(long id) {
        if (!sets.existsById(id)) {
            throw setNotFound();
        }
    }

    private static ApiException setNotFound() {
        return ApiException.notFound("Không tìm thấy bộ câu hỏi.");
    }

    private static ApiException questionNotFound() {
        return ApiException.notFound("Không tìm thấy câu hỏi.");
    }
}
