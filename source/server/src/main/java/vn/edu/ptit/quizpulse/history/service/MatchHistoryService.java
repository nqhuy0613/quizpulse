package vn.edu.ptit.quizpulse.history.service;

import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.quizpulse.api.ApiException;
import vn.edu.ptit.quizpulse.history.repository.MatchAnswerRepository;
import vn.edu.ptit.quizpulse.history.repository.MatchPlayerRepository;
import vn.edu.ptit.quizpulse.history.repository.MatchSessionRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MatchHistoryService {
    private final MatchSessionRepository sessions;
    private final MatchPlayerRepository players;
    private final MatchAnswerRepository answers;

    public Map<String, Object> stats() {
        return Map.of("matches", sessions.count(), "participants", players.count(),
                "answers", answers.count(), "correctAnswers", answers.countByCorrectTrue());
    }

    public List<Map<String, Object>> recent() { return sessions.recent(); }

    public List<Map<String, Object>> dailyActivity() { return sessions.dailyActivity(); }

    public Map<String, Object> personalStats(long accountId) { return players.personalStats(accountId); }

    public List<Map<String, Object>> personalRecent(long accountId) { return players.personalRecent(accountId); }

    public List<Map<String, Object>> personalDaily(long accountId) { return players.personalDaily(accountId); }

    public Map<String, Object> personalDetail(long accountId, long matchId) {
        if (!players.existsByGameSessionIdAndAccountId(matchId, accountId)) {
            throw ApiException.notFound("Không tìm thấy trận đấu trong lịch sử của bạn.");
        }
        return details(matchId);
    }

    public Map<String, Object> details(long matchId) {
        var match = sessions.summary(matchId)
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy trận đấu."));
        return Map.of("match", match, "players", players.participants(matchId), "answers", answers.answers(matchId));
    }
}
