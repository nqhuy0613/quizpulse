package vn.edu.ptit.quizpulse.history.service;

import java.sql.Timestamp;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.quizpulse.history.dto.MatchArchiveData;
import vn.edu.ptit.quizpulse.history.repository.MatchAnswerRepository;
import vn.edu.ptit.quizpulse.history.repository.MatchPlayerRepository;
import vn.edu.ptit.quizpulse.history.repository.MatchSessionRepository;
import vn.edu.ptit.quizpulse.history.repository.entity.MatchAnswerEntity;
import vn.edu.ptit.quizpulse.history.repository.entity.MatchPlayerEntity;
import vn.edu.ptit.quizpulse.history.repository.entity.MatchSessionEntity;

@Service
@RequiredArgsConstructor
public class MatchArchiveService {
    private final MatchSessionRepository sessions;
    private final MatchPlayerRepository players;
    private final MatchAnswerRepository answers;

    @Transactional
    public long archive(MatchArchiveData match) {
        long matchId = sessions.save(new MatchSessionEntity(match.roomCode(), match.quizSetId(),
                match.quizTitle(), match.questionCount(), new Timestamp(match.startedAt()),
                new Timestamp(match.finishedAt()))).getId();
        players.saveAll(match.players().stream()
                .map(p -> new MatchPlayerEntity(matchId, p.playerId(), p.nickname(),
                        p.score(), p.correctCount(), p.answeredCount(), p.accountId()))
                .toList());
        answers.saveAll(match.answers().stream()
                .map(a -> new MatchAnswerEntity(matchId, a.playerId(), a.questionNumber(),
                        a.selectedOption(), a.correctOption(), a.correct(), a.points(),
                        a.responseMs(), new Timestamp(a.submittedAt())))
                .toList());
        return matchId;
    }
}
