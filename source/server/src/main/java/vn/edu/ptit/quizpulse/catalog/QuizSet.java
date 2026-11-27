package vn.edu.ptit.quizpulse.catalog;

public record QuizSet(
        long id, String title, String description, String category,
        int secondsPerQuestion, boolean published, int questionCount) { }
