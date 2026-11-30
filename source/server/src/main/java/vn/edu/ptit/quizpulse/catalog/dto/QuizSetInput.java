package vn.edu.ptit.quizpulse.catalog.dto;

import jakarta.validation.GroupSequence;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@GroupSequence({QuizSetInput.class, QuizSetInput.Category.class, QuizSetInput.Description.class,
        QuizSetInput.Duration.class})
public record QuizSetInput(
        @NotBlank(message = QuizSetInput.TITLE_ERROR)
        @Size(max = 140, message = QuizSetInput.TITLE_ERROR)
        String title,
        @Size(max = 600, message = "Mô tả quá dài.", groups = QuizSetInput.Description.class)
        String description,
        @NotBlank(message = QuizSetInput.CATEGORY_ERROR, groups = QuizSetInput.Category.class)
        @Size(max = 60, message = QuizSetInput.CATEGORY_ERROR, groups = QuizSetInput.Category.class)
        String category,
        @Min(value = 5, message = QuizSetInput.DURATION_ERROR, groups = QuizSetInput.Duration.class)
        @Max(value = 90, message = QuizSetInput.DURATION_ERROR, groups = QuizSetInput.Duration.class)
        Integer secondsPerQuestion,
        Boolean published) {
    private static final String TITLE_ERROR = "Tên bộ câu hỏi phải có 1–140 ký tự.";
    private static final String CATEGORY_ERROR = "Chủ đề phải có 1–60 ký tự.";
    private static final String DURATION_ERROR = "Thời gian mỗi câu phải từ 5 đến 90 giây.";

    interface Category { }
    interface Description { }
    interface Duration { }

    public QuizSetInput {
        title = title == null || title.isBlank() ? null : title.trim();
        description = description == null ? null : description.trim();
        category = category == null || category.isBlank() ? null : category.trim();
    }
}
