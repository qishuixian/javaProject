package learning.boot.day51;

import learning.boot.day35.TeacherResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile("local")
public class OwnedTeacherService {
    public TeacherResponse find(LessonIdentity actor, long requestedId) {
        if (actor == null) { throw new ResponseStatusException(HttpStatus.UNAUTHORIZED); }
        // 在数据返回前做对象级授权，不能只判断“已经登录”。
        if (actor.getTeacherId() != requestedId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return new TeacherResponse(requestedId, requestedId == 10001L ? "张老师" : "李老师", "Java");
    }
}
