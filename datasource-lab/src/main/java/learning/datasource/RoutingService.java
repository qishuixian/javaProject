package learning.datasource;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoutingService {
    private final JdbcTemplate jdbc;
    private final ArchiveService archive;
    public RoutingService(JdbcTemplate jdbc, ArchiveService archive) { this.jdbc = jdbc; this.archive = archive; }
    public String primary() { return jdbc.queryForObject("SELECT label FROM marker WHERE id=1", String.class); }
    public String crossCall() { return archive.read(); }

    @Transactional
    public String alreadyBound() {
        primary(); // 明确取得并使用主库连接。
        return archive.read(); // 路由标记切换不等于已绑定的事务连接切换。
    }

    @Transactional
    public String separateTransaction() {
        primary();
        return archive.newTransaction();
    }
}
