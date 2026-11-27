package learning.boot.day55;

import learning.boot.day52.ScopeIdentity;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@RestController @Profile("local") @RequestMapping("/api/day55/teachers")
public class Day55CountController {
    private final TeacherCountService service;
    public Day55CountController(TeacherCountService service) { this.service=service; }
    @GetMapping
    public CountedTeacherPage query(@RequestAttribute(ScopeIdentity.ATTRIBUTE) ScopeIdentity actor,
            @RequestParam(value="teacherId",required=false) Long teacherId,
            @RequestParam(value="subject",required=false) String subject,
            @RequestParam(value="page",defaultValue="1") int page,
            @RequestParam(value="pageSize",defaultValue="2") int pageSize) {
        return service.query(actor,teacherId,subject,page,pageSize);
    }
}
