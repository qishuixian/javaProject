package learning.boot.day54;

import java.util.*;
import org.slf4j.*;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Profile("local") @RestControllerAdvice(assignableTypes=Day54Controller.class)
public class Day54Advice {
    private static final Logger LOG = LoggerFactory.getLogger(Day54Advice.class);
    @ExceptionHandler(FailClosedTeacherService.ScopeUnavailableException.class)
    public ResponseEntity<Map<String,String>> unavailable(FailClosedTeacherService.ScopeUnavailableException error) {
        String requestId = UUID.randomUUID().toString();
        LOG.error("Day54 scope unavailable requestId="+requestId, error);
        Map<String,String> body = new LinkedHashMap<>();
        body.put("code","SCOPE_UNAVAILABLE"); body.put("message","权限暂不可用，请稍后重试"); body.put("requestId",requestId);
        return ResponseEntity.status(503).body(body);
    }
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String,String>> rejected(ResponseStatusException error) {
        int status = error.getStatus().value();
        return ResponseEntity.status(error.getStatus()).body(Collections.singletonMap("code",
                status == 401 ? "UNAUTHENTICATED" : status == 403 ? "FORBIDDEN" : "NOT_FOUND"));
    }
}
