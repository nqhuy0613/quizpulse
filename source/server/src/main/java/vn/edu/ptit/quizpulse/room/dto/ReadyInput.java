package vn.edu.ptit.quizpulse.room.dto;

import jakarta.validation.constraints.NotNull;

public record ReadyInput(@NotNull(message = "Thiếu trạng thái sẵn sàng.") Boolean ready) { }
