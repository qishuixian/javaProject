package learning.boot.day52;

import java.nio.charset.StandardCharsets;
import java.util.*;
import learning.boot.day35.TeacherResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("local")
@RequestMapping({"/api/day52/teachers", "/api/day53/teachers"})
public class ScopedTeacherController {
    private final TeacherScopeService service;
    public ScopedTeacherController(TeacherScopeService service) { this.service = service; }

    @GetMapping
    public Map<String, Object> list(@RequestAttribute(ScopeIdentity.ATTRIBUTE) ScopeIdentity actor,
            @RequestParam(value="teacherId", required=false) Long filter) {
        List<TeacherResponse> rows = service.visible(actor, filter);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", rows.size()); result.put("records", rows);
        return result;
    }
    @GetMapping("/{id}")
    public TeacherResponse detail(@RequestAttribute(ScopeIdentity.ATTRIBUTE) ScopeIdentity actor,
            @PathVariable("id") long id) { return service.detail(actor, id); }

    @GetMapping("/candidates")
    public List<Map<String, Object>> candidates(@RequestAttribute(ScopeIdentity.ATTRIBUTE) ScopeIdentity actor,
            @RequestParam(value="teacherId", required=false) Long filter) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (TeacherResponse row : service.visible(actor, filter)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", row.getId()); item.put("name", row.getName()); result.add(item);
        }
        return result;
    }
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestAttribute(ScopeIdentity.ATTRIBUTE) ScopeIdentity actor,
            @RequestParam(value="teacherId", required=false) Long filter) {
        StringBuilder csv = new StringBuilder("id,name,subject\r\n");
        // 当前仅固定测试数据，不接收用户提供的单元格文本。
        for (TeacherResponse row : service.visible(actor, filter)) {
            csv.append(row.getId()).append(',').append(row.getName()).append(',').append(row.getSubject()).append("\r\n");
        }
        return ResponseEntity.ok().header("Content-Type", "text/csv;charset=UTF-8")
                .header("Content-Disposition", "attachment; filename=teachers.csv")
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }
}
