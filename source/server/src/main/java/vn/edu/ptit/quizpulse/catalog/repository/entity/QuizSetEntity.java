package vn.edu.ptit.quizpulse.catalog.repository.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.edu.ptit.quizpulse.catalog.dto.QuizSetInput;

@Entity
@Table(name = "quiz_sets")
public class QuizSetEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 140)
    private String title;

    @Column(nullable = false, length = 600)
    private String description;

    @Column(nullable = false, length = 60)
    private String category;

    @Column(name = "seconds_per_question", nullable = false)
    private int secondsPerQuestion;

    @Column(nullable = false)
    private boolean published;

    protected QuizSetEntity() { }

    public QuizSetEntity(QuizSetInput input) {
        update(input);
    }

    public void update(QuizSetInput input) {
        title = input.title();
        description = input.description();
        category = input.category();
        secondsPerQuestion = input.secondsPerQuestion();
        published = input.published();
    }

    public long getId() {
        return id;
    }
}
