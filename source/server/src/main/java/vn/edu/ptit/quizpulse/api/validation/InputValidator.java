package vn.edu.ptit.quizpulse.api.validation;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import vn.edu.ptit.quizpulse.api.ApiException;

@Component
@RequiredArgsConstructor
public class InputValidator {
    private final Validator validator;

    public <T> void requireValidProperty(T input, String property, String errorCode, Class<?>... groups) {
        // Call sites pick the property order so the API can preserve its first error.
        for (var violation : validator.validateProperty(input, property, groups)) {
            throw ApiException.bad(errorCode, violation.getMessage());
        }
    }
}
