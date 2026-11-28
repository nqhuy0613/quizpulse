package vn.edu.ptit.quizpulse.catalog.service;

import java.util.List;
import org.springframework.stereotype.Service;
import vn.edu.ptit.quizpulse.catalog.model.QuizSet;
import vn.edu.ptit.quizpulse.catalog.repository.CatalogRepository;

@Service
public class CatalogService {
    private final CatalogRepository repository;
    public CatalogService(CatalogRepository repository) { this.repository = repository; }
    public List<QuizSet> publicSets() { return repository.publicSets(); }
}
