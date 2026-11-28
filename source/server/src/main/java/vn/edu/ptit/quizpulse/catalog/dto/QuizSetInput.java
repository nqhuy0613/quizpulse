package vn.edu.ptit.quizpulse.catalog.dto;

public record QuizSetInput(String title, String description, String category,
                           Integer secondsPerQuestion, Boolean published) { }
