package vn.edu.ptit.quizpulse.room.dto;

import jakarta.validation.constraints.NotNull;

public record CreateRoomInput(String nickname, @NotNull(message = "Hãy chọn bộ câu hỏi.") Long quizSetId) { }
