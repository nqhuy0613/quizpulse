package vn.edu.ptit.quizpulse.catalog.dto;

import java.util.List;

public record QuestionInput(Integer position, String prompt, List<String> options,
                            Integer correctOption, String difficulty) { }
