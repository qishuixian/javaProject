package learning.persistence;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.util.*;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
// 不加测试级事务：验收 Service 返回后真实提交/回滚状态。
class Day50DataAccessAcceptanceTest {
    @Autowired private TeacherSearchService search;
    @Autowired private TeacherPageService pages;
    @Autowired private TransactionLessonService transactions;
    @Autowired private Day42TeacherMapper mapper;

    private String unique(String prefix) { return prefix + UUID.randomUUID().toString().substring(0, 8); }
    private void cleanup(String name) {
        mapper.delete(new QueryWrapper<TeacherRow>().eq("teacher_name", name));
    }

    @Test void committedRecordIsVisibleToFiltersAndPages() {
        String name = unique("验收提交-");
        long before = pages.query("事务实验", 1, 100).getTotal();
        try {
            transactions.succeed(name);
            List<TeacherRow> found = search.search(name, "事务实验", 1L, "id", "asc");
            assertEquals(1, found.size());
            TeacherPage page = pages.query("事务实验", 1, 100);
            assertEquals(before + 1, page.getTotal());
            assertTrue(page.getRecords().stream().anyMatch(row -> name.equals(row.getName())));
            assertTrue(search.search(name, "不存在的科目", null, null, null).isEmpty());
        } finally { cleanup(name); }
        assertEquals(before, pages.query("事务实验", 1, 100).getTotal());
    }

    @Test void rollbackLeavesNeitherRecordNorInflatedTotal() {
        String name = unique("验收回滚-");
        TeacherPage before = pages.query("事务实验", 1, 100);
        try {
            assertThrows(IllegalStateException.class, () -> transactions.runtimeFailure(name));
            assertTrue(search.search(name, "事务实验", null, null, null).isEmpty());
            TeacherPage after = pages.query("事务实验", 1, 100);
            assertEquals(before.getTotal(), after.getTotal());
            assertEquals(ids(before.getRecords()), ids(after.getRecords()));
        } finally { cleanup(name); }
    }

    @Test void allPagesMatchFilteredResultWithoutDuplicates() {
        List<TeacherRow> expected = search.search(null, "Java", null, "id", "asc");
        assertFalse(expected.isEmpty());
        List<Long> collected = new ArrayList<>();
        for (int page = 1; page <= expected.size(); page++) {
            TeacherPage current = pages.query("Java", page, 1);
            assertEquals(expected.size(), current.getTotal());
            assertEquals(1, current.getCurrentCount());
            collected.addAll(ids(current.getRecords()));
        }
        assertEquals(ids(expected), collected);
        assertEquals(collected.size(), new HashSet<>(collected).size());
        TeacherPage beyond = pages.query("Java", expected.size() + 1, 1);
        assertTrue(beyond.getRecords().isEmpty());
        assertEquals(expected.size(), beyond.getTotal());
    }

    private List<Long> ids(List<TeacherRow> rows) {
        return rows.stream().map(TeacherRow::getId).collect(Collectors.toList());
    }
}
