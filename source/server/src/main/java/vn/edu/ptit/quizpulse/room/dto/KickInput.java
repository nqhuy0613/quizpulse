package vn.edu.ptit.quizpulse.room.dto;

import jakarta.validation.constraints.NotNull;

public record KickInput(@NotNull(message = "Thiếu người chơi cần loại.") String playerId) { }
