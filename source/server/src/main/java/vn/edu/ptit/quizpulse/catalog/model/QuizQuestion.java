package vn.edu.ptit.quizpulse.catalog.model;

import java.util.List;

public record QuizQuestion(
        long id, long quizSetId, int position, String prompt,
        List<String> options, int correctOption, String difficulty) { }
