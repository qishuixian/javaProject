package learning.boot.day52;

import java.util.*;
import java.util.stream.Collectors;
import learning.boot.day35.TeacherResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile("local")
public class TeacherScopeService {
    private final List<TeacherResponse> teachers = Collections.unmodifiableList(Arrays.asList(
            new TeacherResponse(10001L, "张老师", "Java"),
            new TeacherResponse(10002L, "李老师", "数学"),
            new TeacherResponse(10003L, "王老师", "英语")));

    private Set<Long> allowedIds(ScopeIdentity actor) {
        if (actor == null) { throw new ResponseStatusException(HttpStatus.UNAUTHORIZED); }
        if (actor.isAdministrator()) {
            return teachers.stream().map(TeacherResponse::getId).collect(Collectors.toSet());
        }
        return Collections.singleton(actor.getTeacherId());
    }

    public List<TeacherResponse> visible(ScopeIdentity actor, Long requestedId) {
        Set<Long> allowed = allowedIds(actor);
        // 请求筛选只收窄权限集合；绝不能替换权限条件。
        return teachers.stream().filter(t -> allowed.contains(t.getId()))
                .filter(t -> requestedId == null || requestedId.equals(t.getId()))
                .collect(Collectors.toList());
    }

    public TeacherResponse detail(ScopeIdentity actor, long id) {
        if (!actorIsAllowed(actor, id)) { throw new ResponseStatusException(HttpStatus.FORBIDDEN); }
        return visible(actor, id).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private boolean actorIsAllowed(ScopeIdentity actor, long id) {
        Set<Long> allowed = allowedIds(actor);
        // 管理员可请求任意编号，但不存在的资源仍返回404。
        return actor.isAdministrator() || allowed.contains(id);
    }
}
