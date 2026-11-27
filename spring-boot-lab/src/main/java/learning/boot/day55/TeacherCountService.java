package learning.boot.day55;

import java.util.*;
import java.util.stream.Collectors;
import learning.boot.day35.TeacherResponse;
import learning.boot.day52.ScopeIdentity;
import learning.boot.day52.TeacherScopeService;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service @Profile("local")
public class TeacherCountService {
    private final TeacherScopeService scopes;
    public TeacherCountService(TeacherScopeService scopes) { this.scopes=scopes; }
    public CountedTeacherPage query(ScopeIdentity actor, Long teacherId, String subject, int page, int pageSize) {
        if(page<1 || pageSize<1 || pageSize>100) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"页码至少1，每页数量1到100"); }
        // 一次取得授权快照；完整数量也不能绕过权限。
        List<TeacherResponse> authorized=scopes.visible(actor,null);
        String filter=subject==null ? "" : subject.trim();
        List<TeacherResponse> filtered=authorized.stream()
                .filter(t -> teacherId==null || teacherId.equals(t.getId()))
                .filter(t -> filter.isEmpty() || filter.equals(t.getSubject()))
                .sorted(Comparator.comparing(TeacherResponse::getId)).collect(Collectors.toList());
        long offset=((long)page-1)*pageSize;
        List<TeacherResponse> records=offset>=filtered.size() ? Collections.emptyList()
                : new ArrayList<>(filtered.subList((int)offset,(int)Math.min(offset+pageSize,filtered.size())));
        return new CountedTeacherPage(authorized.size(),filtered.size(),page,pageSize,records);
    }
}
