package vn.edu.ptit.quizpulse.catalog.controller;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.ptit.quizpulse.catalog.service.CatalogService;
import vn.edu.ptit.quizpulse.catalog.model.QuizSet;

@RestController
@RequestMapping("/api/quizzes")
@RequiredArgsConstructor
public class CatalogController {
    private final CatalogService catalog;

    @GetMapping
    public List<QuizSet> list() { return catalog.publicSets(); }
}
