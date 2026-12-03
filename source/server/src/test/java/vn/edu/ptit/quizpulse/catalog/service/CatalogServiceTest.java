package vn.edu.ptit.quizpulse.catalog.service;

import java.util.List;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.quizpulse.catalog.dto.QuestionInput;
import vn.edu.ptit.quizpulse.catalog.dto.QuizSetInput;
import vn.edu.ptit.quizpulse.catalog.repository.CatalogRepository;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class CatalogServiceTest {
    private final CatalogRepository repository = mock(CatalogRepository.class);
    private final CatalogService catalog = new CatalogService(repository);

    @Test
    void suppliesQuizSetDefaults() {
        String title = "x".repeat(140);
        catalog.createSet(new QuizSetInput(" " + title + " ", null, " Testing ", null, null));

        verify(repository).createSet(new QuizSetInput(title, "", "Testing", 15, true));
    }

    @Test
    void suppliesQuestionDefaultsAndNormalizesDifficulty() {
        var input = new QuestionInput(null, " Prompt ", List.of(" A ", "B", "C", "D"), 0, " hard ");

        catalog.createQuestion(1, input);

        verify(repository).createQuestion(1, new QuestionInput(1, "Prompt", List.of("A", "B", "C", "D"), 0, "HARD"));
    }
}
