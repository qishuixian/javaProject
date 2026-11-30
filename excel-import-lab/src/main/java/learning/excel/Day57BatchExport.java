package learning.excel;

import java.io.*;
import java.net.URLEncoder;
import java.nio.file.*;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;

public class Day57BatchExport {
    public interface Source {
        // 实现必须在数据源侧应用权限，并按唯一id升序分页。
        List<Item> next(long afterId, int limit, long allowedTeacherId) throws IOException;
    }
    public static class Item {
        public final long id, teacherId;
        public final String name;
        public Item(long id,long teacherId,String name) { this.id=id; this.teacherId=teacherId; this.name=name; }
    }
    public static class SyntheticSource implements Source {
        private final int size;
        public int calls;
        public SyntheticSource(int size) { this.size=size; }
        @Override public List<Item> next(long afterId,int limit,long allowedTeacherId) {
            calls++;
            List<Item> rows=new ArrayList<>();
            for(long id=afterId+1;id<=size && rows.size()<limit;id++) {
                long owner=id%2==0 ? 10001 : 10002;
                if(owner==allowedTeacherId) { rows.add(new Item(id,owner,"教师记录-"+id)); }
            }
            return rows;
        }
    }
    // 本方法不关闭调用方提供的流，适合由文件/HTTP调用层管理流的生命周期。
    public long write(Source source,long allowedTeacherId,OutputStream output) throws IOException {
        if(allowedTeacherId<=0) { throw new IllegalArgumentException("必须提供可信教师范围"); }
        SXSSFWorkbook workbook=new SXSSFWorkbook(100);
        try {
            Sheet sheet=workbook.createSheet("授权教师记录");
            Row header=sheet.createRow(0);
            String[] headers={"记录编号","教师编号","名称"};
            for(int c=0;c<3;c++) { header.createCell(c).setCellValue(headers[c]); sheet.setColumnWidth(c,24*256); }
            long cursor=0, count=0;
            while(true) {
                List<Item> batch=source.next(cursor,500,allowedTeacherId);
                if(batch==null || batch.size()>500) { throw new IOException("数据源批次协议错误"); }
                if(batch.isEmpty()) { break; }
                for(Item item:batch) {
                    if(item==null || item.id<=cursor || item.teacherId!=allowedTeacherId || item.name==null) {
                        throw new IOException("数据源返回越权或非递增记录");
                    }
                    if(count>=1_048_575) { throw new IOException("超出单工作表数据行上限"); }
                    cursor=item.id;
                    Row row=sheet.createRow((int)++count);
                    row.createCell(0).setCellValue(Long.toString(item.id));
                    row.createCell(1).setCellValue(Long.toString(item.teacherId));
                    // 写字符串，不把名称当公式执行。
                    row.createCell(2).setCellValue(item.name);
                }
            }
            workbook.write(output);
            return count;
        } finally {
            try { workbook.close(); } finally { workbook.dispose(); }
        }
    }
    // 先写同目录临时文件，全部成功后发布；失败不留下正式文件。
    public long export(Source source,long allowedTeacherId,Path destination) throws IOException {
        Path target=destination.toAbsolutePath();
        if(Files.exists(target)) { throw new IOException("目标文件已存在，不覆盖"); }
        Path pending=Files.createTempFile(target.getParent(),"day57-pending-",".xlsx");
        try {
            long count;
            try(OutputStream output=Files.newOutputStream(pending)) { count=write(source,allowedTeacherId,output); }
            Files.move(pending,target);
            return count;
        } finally { Files.deleteIfExists(pending); }
    }
    public static String contentDisposition(String filename) throws UnsupportedEncodingException {
        if(filename.contains("\r") || filename.contains("\n") || filename.contains("/") || filename.contains("\\")) {
            throw new IllegalArgumentException("仅允许文件名");
        }
        return "attachment; filename=teachers.xlsx; filename*=UTF-8''"+URLEncoder.encode(filename,"UTF-8").replace("+","%20");
    }
    public static void main(String[] args) throws Exception {
        Path folder=Files.createTempDirectory("day57-");
        Path file=folder.resolve("教师导出.xlsx");
        SyntheticSource source=new SyntheticSource(12000);
        long count=new Day57BatchExport().export(source,10001L,file);
        System.out.println("Day57 文件："+file);
        System.out.println("Day57 授权数据行="+count+"，查询次数="+source.calls);
        System.out.println("Day57 下载头示例："+contentDisposition(file.getFileName().toString()));
    }
}
