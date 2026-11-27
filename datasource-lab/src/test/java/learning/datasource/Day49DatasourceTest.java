package learning.datasource;

import com.baomidou.dynamic.datasource.DynamicRoutingDataSource;
import com.baomidou.dynamic.datasource.exception.CannotFindDataSourceException;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLTransientConnectionException;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class Day49DatasourceTest {
    @Autowired private RoutingService routing;
    @Autowired private ArchiveService archive;
    @Autowired private DataSource datasource;

    @Test void defaultAndCrossBeanReadDifferentDatabases() {
        assertEquals("master", routing.primary()); assertEquals("archive", routing.crossCall());
        assertEquals("master", routing.primary());
    }
    @Test void selfCallDoesNotSwitch() { assertEquals("master", archive.selfCall()); }
    @Test void unknownNameFailsAndDoesNotPolluteNextCall() {
        assertThrows(CannotFindDataSourceException.class, () -> archive.missing());
        assertEquals("master", routing.primary());
    }
    @Test void transactionKeepsBoundConnection() { assertEquals("master", routing.alreadyBound()); }
    @Test void newTransactionCanAcquireOtherConnection() {
        assertEquals("archive", routing.separateTransaction()); assertEquals("master", routing.primary());
    }
    @Test void exhaustedPoolTimesOutAndRecoversAfterClose() throws Exception {
        DataSource physical = ((DynamicRoutingDataSource) datasource).getDataSource("master");
        HikariDataSource pool = physical.unwrap(HikariDataSource.class);
        assertEquals(2, pool.getMaximumPoolSize());
        assertEquals(1000, pool.getConnectionTimeout());
        try (Connection first = physical.getConnection(); Connection second = physical.getConnection()) {
            assertThrows(SQLTransientConnectionException.class, () -> {
                try (Connection unexpected = physical.getConnection()) { fail("连接池不应发放第三个连接"); }
            });
        }
        try (Connection recovered = physical.getConnection()) { assertFalse(recovered.isClosed()); }
    }
}
