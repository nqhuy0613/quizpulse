package vn.edu.ptit.quizpulse.catalog.service;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.quizpulse.api.ApiException;
import vn.edu.ptit.quizpulse.api.validation.InputValidator;
import vn.edu.ptit.quizpulse.catalog.dto.QuestionInput;
import vn.edu.ptit.quizpulse.catalog.dto.QuizSetInput;
import vn.edu.ptit.quizpulse.catalog.repository.CatalogRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class CatalogServiceTest {
    private static final ValidatorFactory VALIDATORS = Validation.buildDefaultValidatorFactory();
    private final CatalogRepository repository = mock(CatalogRepository.class);
    private final CatalogService catalog = new CatalogService(repository, new InputValidator(VALIDATORS.getValidator()));

    @AfterAll
    static void closeValidators() {
        VALIDATORS.close();
    }

    @Test
    void validatesTitleAfterTrimmingAndPreservesDefaults() {
        String title = "x".repeat(140);
        catalog.createSet(new QuizSetInput(" " + title + " ", null, " Testing ", null, null));

        verify(repository).createSet(new QuizSetInput(title, "", "Testing", 15, true));
    }

    @Test
    void rejectsBlankAndOversizedTitlesWithTheExistingError() {
        for (String title : List.of("   ", "\u2003", "\u0001", " " + "x".repeat(141) + " ")) {
            var input = new QuizSetInput(title, null, "Testing", null, null);
            ApiException error = assertThrows(ApiException.class, () -> catalog.createSet(input));
            assertEquals("INVALID_INPUT", error.errorCode());
            assertEquals("Tên bộ câu hỏi phải có 1–140 ký tự.", error.getMessage());
        }
        verifyNoInteractions(repository);
    }

    @Test
    void reportsListShapeBeforePromptAndPromptBeforeChoiceText() {
        var wrongShape = new QuestionInput(null, "", List.of("A"), null, null);
        var wrongPrompt = new QuestionInput(null, "", Arrays.asList(null, "B", "C", "D"), null, null);
        var wrongChoice = new QuestionInput(null, "Prompt", Arrays.asList(null, "B", "C", "D"), null, null);

        ApiException shapeError = assertThrows(ApiException.class, () -> catalog.createQuestion(1, wrongShape));
        ApiException promptError = assertThrows(ApiException.class, () -> catalog.createQuestion(1, wrongPrompt));
        ApiException choiceError = assertThrows(ApiException.class, () -> catalog.createQuestion(1, wrongChoice));

        assertEquals("INVALID_QUESTION", shapeError.errorCode());
        assertEquals("Nội dung câu hỏi phải có 1–800 ký tự.", promptError.getMessage());
        assertEquals("Đáp án phải có 1–350 ký tự.", choiceError.getMessage());
        verifyNoInteractions(repository);
    }

    @Test
    void validatesDifficultyAfterNormalization() {
        var valid = new QuestionInput(null, " Prompt ", List.of(" A ", "B", "C", "D"), 0, " hard ");
        var invalid = new QuestionInput(null, "Prompt", List.of("A", "B", "C", "D"), 0, "unknown");

        catalog.createQuestion(1, valid);
        ApiException error = assertThrows(ApiException.class, () -> catalog.createQuestion(1, invalid));

        verify(repository).createQuestion(1, new QuestionInput(1, "Prompt", List.of("A", "B", "C", "D"), 0, "HARD"));
        assertEquals("Độ khó phải là EASY, MEDIUM hoặc HARD.", error.getMessage());
    }
}
