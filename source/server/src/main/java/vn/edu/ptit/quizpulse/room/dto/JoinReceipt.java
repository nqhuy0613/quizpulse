package vn.edu.ptit.quizpulse.room.dto;

public record JoinReceipt(String roomCode, String playerId, String playerToken, String nickname, boolean host) { }
