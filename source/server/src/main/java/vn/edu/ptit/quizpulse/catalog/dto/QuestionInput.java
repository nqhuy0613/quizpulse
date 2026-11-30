package vn.edu.ptit.quizpulse.catalog.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.GroupSequence;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Set;

@GroupSequence({QuestionInput.class, QuestionInput.Prompt.class, QuestionInput.OptionText.class,
        QuestionInput.CorrectOption.class, QuestionInput.Position.class, QuestionInput.Difficulty.class})
public record QuestionInput(
        @Min(value = 1, message = QuestionInput.POSITION_ERROR, groups = QuestionInput.Position.class)
        @Max(value = 10000, message = QuestionInput.POSITION_ERROR, groups = QuestionInput.Position.class)
        Integer position,
        @NotBlank(message = QuestionInput.PROMPT_ERROR, groups = QuestionInput.Prompt.class)
        @Size(max = 800, message = QuestionInput.PROMPT_ERROR, groups = QuestionInput.Prompt.class)
        String prompt,
        @NotNull(message = QuestionInput.OPTIONS_ERROR)
        @Size(min = 4, max = 4, message = QuestionInput.OPTIONS_ERROR)
        List<@NotBlank(message = QuestionInput.OPTION_TEXT_ERROR, groups = QuestionInput.OptionText.class)
                @Size(max = 350, message = QuestionInput.OPTION_TEXT_ERROR, groups = QuestionInput.OptionText.class)
                String> options,
        @NotNull(message = QuestionInput.CORRECT_OPTION_ERROR, groups = QuestionInput.CorrectOption.class)
        @Min(value = 0, message = QuestionInput.CORRECT_OPTION_ERROR, groups = QuestionInput.CorrectOption.class)
        @Max(value = 3, message = QuestionInput.CORRECT_OPTION_ERROR, groups = QuestionInput.CorrectOption.class)
        Integer correctOption,
        String difficulty) {
    private static final String POSITION_ERROR = "Thứ tự không hợp lệ.";
    private static final String PROMPT_ERROR = "Nội dung câu hỏi phải có 1–800 ký tự.";
    private static final String OPTIONS_ERROR = "Câu hỏi phải có đúng 4 lựa chọn.";
    private static final String OPTION_TEXT_ERROR = "Đáp án phải có 1–350 ký tự.";
    private static final String CORRECT_OPTION_ERROR = "Đáp án đúng phải từ 0 đến 3.";
    private static final Set<String> DIFFICULTIES = Set.of("EASY", "MEDIUM", "HARD");

    interface Prompt { }
    interface OptionText { }
    interface CorrectOption { }
    interface Position { }
    interface Difficulty { }

    public QuestionInput {
        prompt = trimRequiredText(prompt);
        if (options != null) {
            options = options.stream().map(QuestionInput::trimRequiredText).toList();
        }
    }

    private static String trimRequiredText(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public String normalizedDifficulty() {
        return difficulty == null ? "MEDIUM" : difficulty.trim().toUpperCase();
    }

    @JsonIgnore
    @AssertTrue(message = "Độ khó phải là EASY, MEDIUM hoặc HARD.", groups = Difficulty.class)
    public boolean isDifficultySupported() {
        return DIFFICULTIES.contains(normalizedDifficulty());
    }
}
