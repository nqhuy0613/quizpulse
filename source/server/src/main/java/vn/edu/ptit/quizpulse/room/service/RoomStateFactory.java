package vn.edu.ptit.quizpulse.room.service;

import java.util.*;
import org.springframework.stereotype.Component;
import vn.edu.ptit.quizpulse.catalog.model.QuizQuestion;

/** Public read model intentionally never includes the right answer of an open question. */
@Component
public class RoomStateFactory {
    public Map<String, Object> create(GameRoom room, int maxPlayers) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("code", room.code);
        state.put("phase", room.phase.name());
        state.put("quizTitle", room.quizTitle);
        state.put("secondsPerQuestion", room.secondsPerQuestion);
        state.put("questionCount", room.questions.size());
        state.put("currentQuestionNumber", Math.max(0, room.questionIndex + 1));
        state.put("hostId", room.hostId);
        state.put("maxPlayers", maxPlayers);
        state.put("stateVersion", room.version);
        state.put("serverNow", System.currentTimeMillis());
        state.put("deadlineAt", room.deadlineAt);
        state.put("roundId", room.roundId);
        state.put("historyId", room.historyId);
        List<Map<String, Object>> players = new ArrayList<>();
        for (GameRoom.Player p : room.players.values()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", p.id);
            item.put("nickname", p.nickname);
            item.put("host", room.hostId.equals(p.id));
            item.put("ready", p.ready);
            item.put("online", p.online());
            item.put("active", p.active);
            item.put("answered", room.phase == GameRoom.Phase.QUESTION_OPEN && room.submissions.containsKey(p.id));
            item.put("score", p.score);
            item.put("correctCount", p.correctCount);
            item.put("answeredCount", p.answeredCount);
            players.add(item);
        }
        players.sort(Comparator.comparingInt((Map<String,Object> p) -> (int)p.get("score")).reversed()
                .thenComparing(p -> (String)p.get("nickname")));
        state.put("players", players);
        QuizQuestion question = room.currentQuestion();
        if (question != null && room.phase != GameRoom.Phase.COUNTDOWN) {
            Map<String, Object> q = new LinkedHashMap<>();
            q.put("id", question.id());
            q.put("index", room.questionIndex + 1);
            q.put("prompt", question.prompt());
            q.put("options", question.options());
            q.put("difficulty", question.difficulty());
            // The correct option must NEVER be sent while the question is open.
            if (room.phase == GameRoom.Phase.ANSWER_REVEAL
                    || room.phase == GameRoom.Phase.LEADERBOARD
                    || room.phase == GameRoom.Phase.FINISHED) {
                q.put("correctOption", question.correctOption());
            }
            state.put("question", q);
            state.put("answeredCount", room.submissions.size());
        }
        return state;
    }
}
