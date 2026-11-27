package learning.datasource;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ArchiveService {
    private final JdbcTemplate jdbc;
    public ArchiveService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @DS("archive")
    public String read() { return jdbc.queryForObject("SELECT label FROM marker WHERE id=1", String.class); }

    // 无外层事务时 this 调用绕过 DS 代理，因此会读默认库。
    public String selfCall() { return this.read(); }

    @DS("missing")
    public String missing() { return jdbc.queryForObject("SELECT label FROM marker WHERE id=1", String.class); }

    @DS("archive")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public String newTransaction() { return read(); }
}
