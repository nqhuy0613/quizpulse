package vn.edu.ptit.quizpulse.api;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import vn.edu.ptit.quizpulse.catalog.dto.QuestionInput;
import vn.edu.ptit.quizpulse.catalog.dto.QuizSetInput;
import vn.edu.ptit.quizpulse.room.dto.CreateRoomInput;
import vn.edu.ptit.quizpulse.room.dto.KickInput;
import vn.edu.ptit.quizpulse.room.dto.ReadyInput;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, String>> handleApi(ApiException ex) {
        return ResponseEntity.status(ex.status()).body(Map.of("code", ex.errorCode(), "message", ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
        var errors = ex.getBindingResult();
        FieldError fieldError = errors.getFieldError();
        String code = fieldError == null ? "INVALID_INPUT" : validationCode(errors.getTarget(), fieldError.getField());
        var firstError = fieldError == null ? errors.getGlobalError() : fieldError;
        String message = firstError == null ? null : firstError.getDefaultMessage();
        return handleApi(ApiException.bad(code, message == null ? "Dữ liệu đầu vào không hợp lệ." : message));
    }

    private static String validationCode(Object target, String field) {
        if (target instanceof ReadyInput) {
            return "INVALID_READY";
        }
        if (target instanceof KickInput) {
            return "INVALID_KICK";
        }
        if (target instanceof CreateRoomInput) {
            return "INVALID_ROOM";
        }
        if (target instanceof QuizSetInput) {
            return "title".equals(field) || "category".equals(field) ? "INVALID_INPUT" : "INVALID_SET";
        }
        if (target instanceof QuestionInput) {
            return "prompt".equals(field) || field.startsWith("options[") ? "INVALID_INPUT" : "INVALID_QUESTION";
        }
        return "INVALID_INPUT";
    }

    // bat loi khong chuyen duoc tu json --> class java
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleInvalidJson(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("code", "INVALID_JSON", "message", "Dữ liệu JSON không hợp lệ."));
    }
}
