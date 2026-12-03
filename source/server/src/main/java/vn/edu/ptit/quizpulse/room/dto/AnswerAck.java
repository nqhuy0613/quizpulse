package vn.edu.ptit.quizpulse.room.dto;

public record AnswerAck(String type, String requestId, boolean accepted,
                        String code, String message, Integer option) { }
