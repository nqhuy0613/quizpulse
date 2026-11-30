package vn.edu.ptit.quizpulse.catalog.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.quizpulse.api.ApiException;
import vn.edu.ptit.quizpulse.catalog.dto.QuestionInput;
import vn.edu.ptit.quizpulse.catalog.dto.QuizSetInput;
import vn.edu.ptit.quizpulse.catalog.model.QuizQuestion;
import vn.edu.ptit.quizpulse.catalog.model.QuizSet;
import vn.edu.ptit.quizpulse.catalog.repository.CatalogRepository;

@Service
@RequiredArgsConstructor
public class CatalogService {
    private final CatalogRepository repository;

    public List<QuizSet> publicSets() { return repository.publicSets(); }

    public List<QuizSet> allSets() { return repository.allSets(); }
    public QuizSet getSet(long id) { return repository.getSet(id); }
    public List<QuizQuestion> questions(long setId) { return repository.questions(setId); }
    @Transactional public QuizSet createSet(QuizSetInput input) {
        return repository.createSet(applySetDefaults(input));
    }
    @Transactional public QuizSet updateSet(long id, QuizSetInput input) {
        return repository.updateSet(id, applySetDefaults(input));
    }
    @Transactional public void deleteSet(long id) { repository.deleteSet(id); }
    @Transactional public QuizQuestion createQuestion(long setId, QuestionInput input) {
        return repository.createQuestion(setId, applyQuestionDefaults(input));
    }
    @Transactional public QuizQuestion updateQuestion(long id, QuestionInput input) {
        return repository.updateQuestion(id, applyQuestionDefaults(input));
    }
    @Transactional public void deleteQuestion(long id) { repository.deleteQuestion(id); }

    private static QuizSetInput applySetDefaults(QuizSetInput raw) {
        if (raw == null) throw ApiException.bad("INVALID_SET", "Thiếu thông tin bộ câu hỏi.");
        String description = raw.description() == null ? "" : raw.description();
        int seconds = raw.secondsPerQuestion() == null ? 15 : raw.secondsPerQuestion();
        return new QuizSetInput(raw.title(), description, raw.category(), seconds,
                raw.published() == null || raw.published());
    }

    private static QuestionInput applyQuestionDefaults(QuestionInput raw) {
        if (raw == null) {
            throw ApiException.bad("INVALID_QUESTION", "Câu hỏi phải có đúng 4 lựa chọn.");
        }
        int position = raw.position() == null ? 1 : raw.position();
        return new QuestionInput(position, raw.prompt(), raw.options(), raw.correctOption(),
                raw.normalizedDifficulty());
    }
}
