package learning.boot.day52;

import java.util.Collections;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Profile("local")
@RestControllerAdvice(assignableTypes=ScopedTeacherController.class)
public class ScopeAdvice {
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String,String>> handle(ResponseStatusException ex) {
        int status = ex.getStatus().value();
        String code = status == 401 ? "UNAUTHENTICATED" : status == 403 ? "FORBIDDEN" : "NOT_FOUND";
        return ResponseEntity.status(ex.getStatus()).body(Collections.singletonMap("code", code));
    }
}
