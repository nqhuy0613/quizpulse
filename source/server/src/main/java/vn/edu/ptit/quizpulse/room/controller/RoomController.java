package vn.edu.ptit.quizpulse.room.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.ptit.quizpulse.room.dto.CreateRoomInput;
import vn.edu.ptit.quizpulse.room.dto.JoinReceipt;
import vn.edu.ptit.quizpulse.room.dto.JoinRoomInput;
import vn.edu.ptit.quizpulse.room.service.RoomService;
import vn.edu.ptit.quizpulse.security.service.IdentityService;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {
    private final RoomService rooms;
    private final IdentityService identities;

    @GetMapping("/current")
    public ResponseEntity<JoinReceipt> current(HttpServletRequest request, HttpServletResponse response) {
        return rooms.current(identities.current(request, response))
                .map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping
    public JoinReceipt create(@Valid @RequestBody CreateRoomInput input, HttpServletRequest request,
            HttpServletResponse response) {
        return rooms.create(input, request, response);
    }

    @PostMapping("/{code}/join")
    public JoinReceipt join(@PathVariable String code, @RequestBody JoinRoomInput input, HttpServletRequest request,
            HttpServletResponse response) {
        return rooms.join(code, input, request, response);
    }

    @GetMapping("/{code}/state")
    public Map<String, Object> state(@PathVariable String code, @RequestHeader("X-Player-Token") String token,
            HttpServletRequest request, HttpServletResponse response) {
        return rooms.state(code, token, identities.current(request, response));
    }
}
