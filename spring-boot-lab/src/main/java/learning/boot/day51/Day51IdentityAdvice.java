package learning.boot.day51;

import java.util.Collections;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@Profile("local")
@RestControllerAdvice(assignableTypes = Day51IdentityController.class)
public class Day51IdentityAdvice {
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> denied(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatus()).body(Collections.singletonMap("code",
                error.getStatus().value() == 401 ? "UNAUTHENTICATED" : "FORBIDDEN"));
    }
}
