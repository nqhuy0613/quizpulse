package vn.edu.ptit.quizpulse.catalog.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.ptit.quizpulse.catalog.dto.QuestionInput;
import vn.edu.ptit.quizpulse.catalog.dto.QuizSetInput;
import vn.edu.ptit.quizpulse.catalog.model.QuizQuestion;
import vn.edu.ptit.quizpulse.catalog.model.QuizSet;
import vn.edu.ptit.quizpulse.catalog.service.CatalogService;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {
    private final CatalogService catalog;

    @GetMapping("/quizzes")
    public List<QuizSet> list() {
        return catalog.allSets();
    }

    @PostMapping("/quizzes")
    public QuizSet create(@Valid @RequestBody QuizSetInput payload) {
        return catalog.createSet(payload);
    }

    @PutMapping("/quizzes/{id}")
    public QuizSet update(@PathVariable long id, @Valid @RequestBody QuizSetInput payload) {
        return catalog.updateSet(id, payload);
    }

    @DeleteMapping("/quizzes/{id}")
    public Map<String, Boolean> delete(@PathVariable long id) {
        catalog.deleteSet(id);
        return Map.of("deleted", true);
    }

    @GetMapping("/quizzes/{id}/questions")
    public List<QuizQuestion> questions(@PathVariable long id) {
        return catalog.questions(id);
    }

    @PostMapping("/quizzes/{id}/questions")
    public QuizQuestion addQuestion(@PathVariable long id, @Valid @RequestBody QuestionInput payload) {
        return catalog.createQuestion(id, payload);
    }

    @PutMapping("/questions/{id}")
    public QuizQuestion editQuestion(@PathVariable long id, @Valid @RequestBody QuestionInput payload) {
        return catalog.updateQuestion(id, payload);
    }

    @DeleteMapping("/questions/{id}")
    public Map<String, Boolean> deleteQuestion(@PathVariable long id) {
        catalog.deleteQuestion(id);
        return Map.of("deleted", true);
    }
}
