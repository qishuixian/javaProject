package learning.excel;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class Day57ExportTest {
    @TempDir Path directory;
    @Test void batchesExportOnlyAllowedRowsAndKeepOrder() throws Exception {
        Path file=directory.resolve("教师导出.xlsx");
        Day57BatchExport.SyntheticSource source=new Day57BatchExport.SyntheticSource(12000);
        assertEquals(6000,new Day57BatchExport().export(source,10001,file));
        assertEquals(13,source.calls);
        try(InputStream input=Files.newInputStream(file); XSSFWorkbook workbook=new XSSFWorkbook(input)) {
            Sheet sheet=workbook.getSheetAt(0); assertEquals(6000,sheet.getLastRowNum());
            assertEquals("名称",sheet.getRow(0).getCell(2).getStringCellValue());
            for(int row=1;row<=6000;row++) {
                assertEquals(Long.toString(row*2L),sheet.getRow(row).getCell(0).getStringCellValue());
                assertEquals("10001",sheet.getRow(row).getCell(1).getStringCellValue());
            }
        }
        Files.delete(file); // Windows 下也应可删除，验证读取与写入文件句柄已释放。
    }
    @Test void emptyScopeProducesHeaderOnly() throws Exception {
        Path file=directory.resolve("empty.xlsx");
        assertEquals(0,new Day57BatchExport().export(new Day57BatchExport.SyntheticSource(10),999,file));
        try(InputStream input=Files.newInputStream(file); XSSFWorkbook book=new XSSFWorkbook(input)) {
            assertEquals(0,book.getSheetAt(0).getLastRowNum());
        }
    }
    @Test void invalidSourceNeverPublishesFile() throws Exception {
        for(boolean unauthorized:new boolean[]{true,false}) {
            Path file=directory.resolve("bad-"+unauthorized+".xlsx");
            Day57BatchExport.Source source=(after,limit,owner)->Collections.singletonList(
                    new Day57BatchExport.Item(unauthorized?1:0,unauthorized?10002:10001,"test"));
            assertThrows(IOException.class,()->new Day57BatchExport().export(source,10001,file));
            assertFalse(Files.exists(file));
        }
        try(java.util.stream.Stream<Path> files=Files.list(directory)) { assertEquals(0,files.count()); }
    }
    @Test void providerFailureCleansPendingFile() throws Exception {
        Path file=directory.resolve("failed.xlsx");
        assertThrows(IOException.class,()->new Day57BatchExport().export((a,l,o)->{throw new IOException("source failed");},10001,file));
        assertFalse(Files.exists(file));
        try(java.util.stream.Stream<Path> files=Files.list(directory)) { assertEquals(0,files.count()); }
    }
    @Test void outputFailurePropagatesAndCallerOwnsStream() throws Exception {
        class Broken extends OutputStream {
            boolean closed;
            public void write(int value) throws IOException {throw new IOException("disk full");}
            public void close() {closed=true;}
        }
        Broken output=new Broken();
        assertThrows(IOException.class,()->new Day57BatchExport().write(new Day57BatchExport.SyntheticSource(10),10001,output));
        assertFalse(output.closed);
    }
    @Test void chineseDownloadHeaderAndExistingFilesAreHandled() throws Exception {
        String header=Day57BatchExport.contentDisposition("教师 导出.xlsx");
        assertTrue(header.contains("filename=teachers.xlsx")); assertTrue(header.contains("filename*=UTF-8''"));
        assertTrue(header.contains("%20")); assertFalse(header.contains("\r"));
        assertEquals("教师 导出.xlsx",java.net.URLDecoder.decode(header.split("UTF-8''")[1],"UTF-8"));
        assertThrows(IllegalArgumentException.class,()->Day57BatchExport.contentDisposition("a\r\nBad: x"));
        Path existing=directory.resolve("existing.xlsx"); Files.write(existing,new byte[]{42});
        assertThrows(IOException.class,()->new Day57BatchExport().export(new Day57BatchExport.SyntheticSource(10),10001,existing));
        assertArrayEquals(new byte[]{42},Files.readAllBytes(existing));
    }
}
