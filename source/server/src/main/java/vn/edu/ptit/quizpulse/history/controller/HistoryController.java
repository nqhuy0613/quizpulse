package vn.edu.ptit.quizpulse.history.controller;

import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.ptit.quizpulse.history.service.MatchHistoryService;
import vn.edu.ptit.quizpulse.security.service.IdentityService;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class HistoryController {
    private final MatchHistoryService history;
    private final IdentityService identities;

    @GetMapping("/time")
    public Map<String, Long> clock() { return Map.of("serverNow", System.currentTimeMillis()); }

    @GetMapping("/me/stats")
    public Map<String, Object> mine() { return history.personalStats(identities.requireUser().id()); }

    @GetMapping("/me/history")
    public List<Map<String, Object>> myHistory() { return history.personalRecent(identities.requireUser().id()); }

    @GetMapping("/me/history/{id}")
    public Map<String, Object> myMatch(@PathVariable long id) {
        return history.personalDetail(identities.requireUser().id(), id);
    }

    @GetMapping("/me/stats/daily")
    public List<Map<String, Object>> myDaily() { return history.personalDaily(identities.requireUser().id()); }

    @GetMapping("/admin/stats")
    public Map<String, Object> stats() { return history.stats(); }

    @GetMapping("/admin/stats/daily")
    public List<Map<String, Object>> daily() { return history.dailyActivity(); }

    @GetMapping("/admin/history")
    public List<Map<String, Object>> recent() { return history.recent(); }

    @GetMapping("/admin/history/{id}")
    public Map<String, Object> detail(@PathVariable long id) { return history.details(id); }
}
