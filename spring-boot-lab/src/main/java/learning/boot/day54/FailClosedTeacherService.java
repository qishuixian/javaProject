package learning.boot.day54;

import java.util.*;
import java.util.stream.Collectors;
import learning.boot.day35.TeacherResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service @Profile("local")
public class FailClosedTeacherService {
    private final DemoScopeProvider provider;
    private final List<TeacherResponse> rows = Arrays.asList(
            new TeacherResponse(10001L,"张老师","Java"), new TeacherResponse(10002L,"李老师","数学"));
    public FailClosedTeacherService(DemoScopeProvider provider) { this.provider = provider; }

    private Set<Long> scope(String account) {
        if (account == null) { throw new ResponseStatusException(HttpStatus.UNAUTHORIZED); }
        if ("disabled".equals(account)) { throw new ResponseStatusException(HttpStatus.FORBIDDEN); }
        try {
            Set<Long> ids = provider.allowedIds(account);
            if (ids == null || ids.stream().anyMatch(id -> id == null || id <= 0)) {
                throw new IllegalStateException("权限提供方返回无效范围");
            }
            return new HashSet<>(ids); // 本次操作只获取一次范围并复制。
        } catch (RuntimeException error) {
            throw new ScopeUnavailableException(error);
        }
    }
    public List<TeacherResponse> list(String account) {
        Set<Long> allowed = scope(account);
        return rows.stream().filter(row -> allowed.contains(row.getId())).collect(Collectors.toList());
    }
    public TeacherResponse detail(String account, long id) {
        Set<Long> allowed = scope(account);
        if (!allowed.contains(id)) { throw new ResponseStatusException(HttpStatus.FORBIDDEN); }
        return rows.stream().filter(row -> row.getId() == id).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
    public static class ScopeUnavailableException extends RuntimeException {
        public ScopeUnavailableException(Throwable cause) { super("权限服务不可用", cause); }
    }
}
