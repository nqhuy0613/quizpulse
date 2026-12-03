package vn.edu.ptit.quizpulse.catalog.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import vn.edu.ptit.quizpulse.api.ApiExceptionHandler;
import vn.edu.ptit.quizpulse.catalog.dto.QuestionInput;
import vn.edu.ptit.quizpulse.catalog.dto.QuizSetInput;
import vn.edu.ptit.quizpulse.catalog.service.CatalogService;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminControllerValidationTest {
    private final CatalogService catalog = mock(CatalogService.class);
    private final ObjectMapper json = new ObjectMapper();
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new AdminController(catalog))
            .setControllerAdvice(new ApiExceptionHandler()).build();

    @Test
    void rejectsBlankAndOversizedTitlesWithTheExistingError() throws Exception {
        for (String title : List.of("   ", "\u2003", "\u0001", " " + "x".repeat(141) + " ")) {
            var input = new QuizSetInput(title, null, "Testing", null, null);
            mvc.perform(post("/api/admin/quizzes").contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsString(input)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                    .andExpect(jsonPath("$.message").value("Tên bộ câu hỏi phải có 1–140 ký tự."));
        }
        verifyNoInteractions(catalog);
    }

    @Test
    void reportsCategoryBeforeDescriptionAndDuration() throws Exception {
        var input = new QuizSetInput("Quiz", "x".repeat(601), "", 4, null);

        mvc.perform(put("/api/admin/quizzes/1").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(input)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.message").value("Chủ đề phải có 1–60 ký tự."));
        verifyNoInteractions(catalog);
    }

    @Test
    void reportsListShapeBeforePromptAndPromptBeforeChoiceText() throws Exception {
        var wrongShape = new QuestionInput(null, "", List.of("A"), null, null);
        var wrongPrompt = new QuestionInput(null, "", Arrays.asList(null, "B", "C", "D"), null, null);
        var wrongChoice = new QuestionInput(null, "Prompt", Arrays.asList(null, "B", "C", "D"), null, null);

        submitQuestion(wrongShape)
                .andExpect(jsonPath("$.code").value("INVALID_QUESTION"))
                .andExpect(jsonPath("$.message").value("Câu hỏi phải có đúng 4 lựa chọn."));
        submitQuestion(wrongPrompt)
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.message").value("Nội dung câu hỏi phải có 1–800 ký tự."));
        submitQuestion(wrongChoice)
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.message").value("Đáp án phải có 1–350 ký tự."));
        verifyNoInteractions(catalog);
    }

    @Test
    void rejectsUnsupportedDifficultyOnUpdate() throws Exception {
        var input = new QuestionInput(null, "Prompt", List.of("A", "B", "C", "D"), 0, "unknown");

        mvc.perform(put("/api/admin/questions/1").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(input)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_QUESTION"))
                .andExpect(jsonPath("$.message").value("Độ khó phải là EASY, MEDIUM hoặc HARD."));
        verifyNoInteractions(catalog);
    }

    private ResultActions submitQuestion(QuestionInput input) throws Exception {
        return mvc.perform(post("/api/admin/quizzes/1/questions").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(input)))
                .andExpect(status().isBadRequest());
    }
}
