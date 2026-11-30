package learning.boot.day59;

import java.util.*;
import learning.boot.day52.ScopeIdentity;
import learning.boot.day52.TeacherScopeService;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@RestController @Profile("local") @RequestMapping("/api/day59/teachers")
public class SafeQueryController {
    private final TeacherScopeService scopes;
    public SafeQueryController(TeacherScopeService scopes) { this.scopes=scopes; }
    @GetMapping
    public Map<String,Object> query(@RequestAttribute(ScopeIdentity.ATTRIBUTE) ScopeIdentity actor,
            @RequestParam(required=false) Long teacherId,
            @RequestParam(defaultValue="1") int page,
            @RequestParam(defaultValue="20") int pageSize,
            @RequestParam(defaultValue="id") String sort) {
        if(page<1 || pageSize<1 || pageSize>100) throw new IllegalArgumentException("分页范围不合法");
        if(!Arrays.asList("id","name","subject").contains(sort)) throw new IllegalArgumentException("排序字段不合法");
        List<?> rows=scopes.visible(actor, teacherId);
        Map<String,Object> result=new LinkedHashMap<>(); result.put("total",rows.size()); result.put("page",page); result.put("pageSize",pageSize); result.put("records",rows); return result;
    }
}
