package learning.boot.day51;

import java.util.Collections;
import java.util.Map;
import learning.boot.day35.TeacherResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("local")
@RequestMapping("/api/day51")
public class Day51IdentityController {
    private final OwnedTeacherService service;
    public Day51IdentityController(OwnedTeacherService service) { this.service = service; }

    @GetMapping("/me")
    public Map<String, Long> me(@RequestAttribute(LessonIdentity.ATTRIBUTE) LessonIdentity actor) {
        return Collections.singletonMap("teacherId", actor.getTeacherId());
    }

    @GetMapping("/teachers/{id}")
    public TeacherResponse teacher(@RequestAttribute(LessonIdentity.ATTRIBUTE) LessonIdentity actor,
            @PathVariable("id") long id) { return service.find(actor, id); }
}
