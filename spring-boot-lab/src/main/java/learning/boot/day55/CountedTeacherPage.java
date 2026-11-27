package learning.boot.day55;

import java.util.List;
import learning.boot.day35.TeacherResponse;

public class CountedTeacherPage {
    private final long databaseTotal;
    private final long total;
    private final int page;
    private final int pageSize;
    private final List<TeacherResponse> records;
    public CountedTeacherPage(long databaseTotal, long total, int page, int pageSize, List<TeacherResponse> records) {
        this.databaseTotal=databaseTotal; this.total=total; this.page=page; this.pageSize=pageSize; this.records=records;
    }
    public long getDatabaseTotal() { return databaseTotal; }
    public long getTotal() { return total; }
    public int getPage() { return page; }
    public int getPageSize() { return pageSize; }
    public int getCurrentCount() { return records.size(); }
    public List<TeacherResponse> getRecords() { return records; }
}
