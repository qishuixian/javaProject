package learning.boot.day54;

import java.nio.charset.StandardCharsets;
import java.util.*;
import learning.boot.day35.TeacherResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController @Profile("local") @RequestMapping("/api/day54/teachers")
public class Day54Controller {
    private final FailClosedTeacherService service;
    public Day54Controller(FailClosedTeacherService service) { this.service = service; }
    @GetMapping
    public Map<String,Object> list(@RequestAttribute(FailureIdentityConfig.ATTRIBUTE) String account) {
        List<TeacherResponse> rows = service.list(account);
        Map<String,Object> result = new LinkedHashMap<>();
        result.put("total",rows.size()); result.put("records",rows); return result;
    }
    @GetMapping("/{id}")
    public TeacherResponse detail(@RequestAttribute(FailureIdentityConfig.ATTRIBUTE) String account,
            @PathVariable("id") long id) { return service.detail(account,id); }
    @GetMapping("/candidates")
    public List<Map<String,Object>> candidates(@RequestAttribute(FailureIdentityConfig.ATTRIBUTE) String account) {
        List<Map<String,Object>> result = new ArrayList<>();
        for(TeacherResponse row : service.list(account)) {
            Map<String,Object> item = new LinkedHashMap<>();
            item.put("id",row.getId()); item.put("name",row.getName()); result.add(item);
        }
        return result;
    }
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestAttribute(FailureIdentityConfig.ATTRIBUTE) String account) {
        List<TeacherResponse> rows = service.list(account); // 授权成功之后才生成下载内容。
        StringBuilder csv = new StringBuilder("id,name,subject\r\n");
        for(TeacherResponse row : rows) { csv.append(row.getId()).append(',').append(row.getName()).append(',').append(row.getSubject()).append("\r\n"); }
        return ResponseEntity.ok().header("Content-Type","text/csv;charset=UTF-8")
                .header("Content-Disposition","attachment; filename=teachers.csv")
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }
}
