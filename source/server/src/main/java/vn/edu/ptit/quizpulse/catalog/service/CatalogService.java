package vn.edu.ptit.quizpulse.catalog.service;

import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.quizpulse.api.ApiException;
import vn.edu.ptit.quizpulse.catalog.dto.QuestionInput;
import vn.edu.ptit.quizpulse.catalog.dto.QuizSetInput;
import vn.edu.ptit.quizpulse.catalog.model.QuizQuestion;
import vn.edu.ptit.quizpulse.catalog.model.QuizSet;
import vn.edu.ptit.quizpulse.catalog.repository.CatalogRepository;

@Service
public class CatalogService {
    private final CatalogRepository repository;
    public CatalogService(CatalogRepository repository) { this.repository = repository; }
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

    private static QuizSetInput validateSet(QuizSetInput raw) {
        if (raw == null) throw ApiException.bad("INVALID_SET", "Thiếu thông tin bộ câu hỏi.");
        String title = required(raw.title(), "Tên bộ câu hỏi", 140);
        String category = required(raw.category(), "Chủ đề", 60);
        String description = raw.description() == null ? "" : raw.description().trim();
        if (description.length() > 600) throw ApiException.bad("INVALID_SET", "Mô tả quá dài.");
        int seconds = raw.secondsPerQuestion() == null ? 15 : raw.secondsPerQuestion();
        if (seconds < 5 || seconds > 90) throw ApiException.bad("INVALID_SET", "Thời gian mỗi câu phải từ 5 đến 90 giây.");
        return new QuizSetInput(title, description, category, seconds, raw.published() == null || raw.published());
    }

    private static QuestionInput validateQuestion(QuestionInput raw) {
        if (raw == null || raw.options() == null || raw.options().size() != 4) {
            throw ApiException.bad("INVALID_QUESTION", "Câu hỏi phải có đúng 4 lựa chọn.");
        }
        String prompt = required(raw.prompt(), "Nội dung câu hỏi", 800);
        List<String> options = raw.options().stream().map(s -> required(s, "Đáp án", 350)).toList();
        int correct = raw.correctOption() == null ? -1 : raw.correctOption();
        if (correct < 0 || correct > 3) throw ApiException.bad("INVALID_QUESTION", "Đáp án đúng phải từ 0 đến 3.");
        int position = raw.position() == null ? 1 : raw.position();
        if (position < 1 || position > 10000) throw ApiException.bad("INVALID_QUESTION", "Thứ tự không hợp lệ.");
        String difficulty = raw.difficulty() == null ? "MEDIUM" : raw.difficulty().trim().toUpperCase();
        if (!Set.of("EASY", "MEDIUM", "HARD").contains(difficulty)) {
            throw ApiException.bad("INVALID_QUESTION", "Độ khó phải là EASY, MEDIUM hoặc HARD.");
        }
        return new QuestionInput(position, prompt, options, correct, difficulty);
    }

    private static String required(String text, String field, int maxLength) {
        if (text == null || text.isBlank() || text.trim().length() > maxLength) {
            throw ApiException.bad("INVALID_INPUT", field + " phải có 1–" + maxLength + " ký tự.");
        }
        return text.trim();
    }
}
