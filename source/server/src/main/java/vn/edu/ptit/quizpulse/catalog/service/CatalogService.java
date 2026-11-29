package vn.edu.ptit.quizpulse.catalog.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.quizpulse.api.ApiException;
import vn.edu.ptit.quizpulse.api.validation.InputValidator;
import vn.edu.ptit.quizpulse.catalog.dto.QuestionInput;
import vn.edu.ptit.quizpulse.catalog.dto.QuizSetInput;
import vn.edu.ptit.quizpulse.catalog.model.QuizQuestion;
import vn.edu.ptit.quizpulse.catalog.model.QuizSet;
import vn.edu.ptit.quizpulse.catalog.repository.CatalogRepository;

@Service
@RequiredArgsConstructor
public class CatalogService {
    private final CatalogRepository repository;
    private final InputValidator validation;


    public List<QuizSet> publicSets() { return repository.publicSets(); }

    public List<QuizSet> allSets() { return repository.allSets(); }
    public List<QuizQuestion> questions(long setId) { return repository.questions(setId); }
    @Transactional public QuizSet createSet(QuizSetInput input) {
        return repository.createSet(validateSet(input));
    }
    @Transactional public QuizSet updateSet(long id, QuizSetInput input) {
        return repository.updateSet(id, validateSet(input));
    }
    @Transactional public void deleteSet(long id) { repository.deleteSet(id); }
    @Transactional public QuizQuestion createQuestion(long setId, QuestionInput input) {
        return repository.createQuestion(setId, validateQuestion(input));
    }
    @Transactional public QuizQuestion updateQuestion(long id, QuestionInput input) {
        return repository.updateQuestion(id, validateQuestion(input));
    }
    @Transactional public void deleteQuestion(long id) { repository.deleteQuestion(id); }

    private QuizSetInput validateSet(QuizSetInput raw) {
        if (raw == null) throw ApiException.bad("INVALID_SET", "Thiếu thông tin bộ câu hỏi.");
        validation.requireValidProperty(raw, "title", "INVALID_INPUT");
        validation.requireValidProperty(raw, "category", "INVALID_INPUT");
        validation.requireValidProperty(raw, "description", "INVALID_SET");
        validation.requireValidProperty(raw, "secondsPerQuestion", "INVALID_SET");
        String description = raw.description() == null ? "" : raw.description();
        int seconds = raw.secondsPerQuestion() == null ? 15 : raw.secondsPerQuestion();
        return new QuizSetInput(raw.title(), description, raw.category(), seconds,
                raw.published() == null || raw.published());
    }

    private QuestionInput validateQuestion(QuestionInput raw) {
        if (raw == null) {
            throw ApiException.bad("INVALID_QUESTION", "Câu hỏi phải có đúng 4 lựa chọn.");
        }
        validation.requireValidProperty(raw, "options", "INVALID_QUESTION");
        validation.requireValidProperty(raw, "prompt", "INVALID_INPUT");
        validation.requireValidProperty(raw, "options", "INVALID_INPUT", QuestionInput.OptionText.class);
        validation.requireValidProperty(raw, "correctOption", "INVALID_QUESTION");
        validation.requireValidProperty(raw, "position", "INVALID_QUESTION");
        validation.requireValidProperty(raw, "difficultySupported", "INVALID_QUESTION");
        int position = raw.position() == null ? 1 : raw.position();
        return new QuestionInput(position, raw.prompt(), raw.options(), raw.correctOption(),
                raw.normalizedDifficulty());
    }
}
