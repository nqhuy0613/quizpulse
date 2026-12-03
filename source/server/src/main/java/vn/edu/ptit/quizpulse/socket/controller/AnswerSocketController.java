package vn.edu.ptit.quizpulse.socket.controller;

import java.security.Principal;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import vn.edu.ptit.quizpulse.api.ApiException;
import vn.edu.ptit.quizpulse.room.dto.AnswerAck;
import vn.edu.ptit.quizpulse.room.dto.AnswerCommand;
import vn.edu.ptit.quizpulse.room.service.RoomService;

@Controller
@RequiredArgsConstructor
public class AnswerSocketController {
    private final RoomService rooms;
    private final SimpMessagingTemplate messaging;

    @MessageMapping("/rooms/{code}/answer")
    public void submit(@DestinationVariable String code,
                       AnswerCommand command, Principal principal) {
        if (principal == null) return;
        try {
            AnswerAck ack = rooms.answer(code, principal.getName(), command);
            messaging.convertAndSendToUser(principal.getName(), "/queue/acks", ack);
        } catch (ApiException ex) {
            messaging.convertAndSendToUser(principal.getName(), "/queue/acks",
                    Map.of("type", "ANSWER_ACK", "accepted", false,
                            "code", ex.errorCode(), "message", ex.getMessage()));
        }
    }
}
