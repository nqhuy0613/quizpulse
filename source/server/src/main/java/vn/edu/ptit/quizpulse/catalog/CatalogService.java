package vn.edu.ptit.quizpulse.catalog;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class CatalogService {
    private final CatalogRepository repository;
    public CatalogService(CatalogRepository repository) { this.repository = repository; }
    public List<QuizSet> publicSets() { return repository.publicSets(); }
}
