package vn.edu.ptit.quizpulse.catalog.repository.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.List;
import vn.edu.ptit.quizpulse.catalog.dto.QuestionInput;
import vn.edu.ptit.quizpulse.catalog.model.QuizQuestion;

@Entity
@Table(name = "questions")
public class QuestionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "quiz_set_id", nullable = false, updatable = false)
    private long quizSetId;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false, length = 800)
    private String prompt;

    @Column(name = "option_a", nullable = false, length = 350)
    private String optionA;

    @Column(name = "option_b", nullable = false, length = 350)
    private String optionB;

    @Column(name = "option_c", nullable = false, length = 350)
    private String optionC;

    @Column(name = "option_d", nullable = false, length = 350)
    private String optionD;

    @Column(name = "correct_option", nullable = false)
    private int correctOption;

    @Column(nullable = false, length = 20)
    private String difficulty;

    protected QuestionEntity() { }

    public QuestionEntity(long quizSetId, QuestionInput input) {
        this.quizSetId = quizSetId;
        update(input);
    }

    public void update(QuestionInput input) {
        position = input.position();
        prompt = input.prompt();
        optionA = input.options().get(0);
        optionB = input.options().get(1);
        optionC = input.options().get(2);
        optionD = input.options().get(3);
        correctOption = input.correctOption();
        difficulty = input.difficulty();
    }

    public QuizQuestion toQuizQuestion() {
        return new QuizQuestion(id, quizSetId, position, prompt,
                List.of(optionA, optionB, optionC, optionD), correctOption, difficulty);
    }
}
