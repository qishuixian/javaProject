package learning.excel;

import java.nio.file.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class Day56ExcelTest {
    @TempDir Path directory;
    private XSSFWorkbook book(String... values) {
        XSSFWorkbook book=new XSSFWorkbook(); Sheet sheet=book.createSheet("教师");
        Row header=sheet.createRow(0); for(int c=0;c<3;c++) { header.createCell(c).setCellValue(TeacherExcelReader.HEADERS[c]); }
        if(values.length>0) { Row row=sheet.createRow(1); for(int c=0;c<values.length;c++) { row.createCell(c).setCellValue(values[c]); } }
        return book;
    }
    @Test void sampleProducesExactRowErrors() throws Exception {
        Path file=directory.resolve("sample.xlsx"); Day56ExcelImport.sample(file);
        TeacherExcelReader.Report result=new TeacherExcelReader().read(file);
        assertEquals(5,result.dataRows); assertEquals(1,result.valid.size()); assertEquals("10004",result.valid.get(0).id);
        assertEquals(4,result.errors.size()); assertFalse(result.canImport());
        assertArrayEquals(new int[]{2,3,4,5},result.errors.stream().mapToInt(error->error.row).toArray());
    }
    @Test void validWorkbookRoundTripsWithChineseAndWhitespace() throws Exception {
        Path file=directory.resolve("valid.xlsx");
        try(XSSFWorkbook book=book("10001"," 张老师 ","13800000001"); java.io.OutputStream out=Files.newOutputStream(file)) { book.write(out); }
        TeacherExcelReader.Report report=new TeacherExcelReader().read(file);
        assertTrue(report.canImport()); assertEquals("张老师",report.valid.get(0).name);
    }
    @Test void numericAndFormulaCellsAreRejected() throws Exception {
        try(XSSFWorkbook book=book("10001","张老师","13800000001")) {
            book.getSheetAt(0).getRow(1).getCell(0).setCellValue(10001);
            book.getSheetAt(0).getRow(1).getCell(2).setCellFormula("1+1");
            TeacherExcelReader.Report report=new TeacherExcelReader().validate(book);
            assertEquals(2,report.errors.size()); assertTrue(report.valid.isEmpty());
        }
    }
    @Test void missingCellAndBadIdAreReported() throws Exception {
        try(XSSFWorkbook book=book("wrong","张老师")) {
            TeacherExcelReader.Report report=new TeacherExcelReader().validate(book);
            assertEquals(2,report.errors.size()); assertFalse(report.canImport());
        }
    }
    @Test void emptyWorkbookAndBlankRowsAreNotImportable() throws Exception {
        try(XSSFWorkbook book=book()) {
            book.getSheetAt(0).createRow(3).createCell(0).setCellValue(" ");
            TeacherExcelReader.Report report=new TeacherExcelReader().validate(book);
            assertEquals(0,report.dataRows); assertFalse(report.canImport());
        }
    }
    @Test void schemaAndRowLimitsAreEnforced() throws Exception {
        try(XSSFWorkbook book=book()) {
            book.getSheetAt(0).getRow(0).getCell(0).setCellValue("错误列名");
            assertThrows(IllegalArgumentException.class,()->new TeacherExcelReader().validate(book));
        }
        try(XSSFWorkbook book=book()) {
            book.getSheetAt(0).createRow(101);
            assertThrows(IllegalArgumentException.class,()->new TeacherExcelReader().validate(book));
        }
    }
    @Test void invalidFileAndOversizedFileAreRejected() throws Exception {
        Path file=directory.resolve("fake.xlsx"); Files.write(file,new byte[]{1,2,3});
        assertThrows(Exception.class,()->new TeacherExcelReader().read(file));
        Files.write(file,new byte[1024*1024+1]);
        assertThrows(IllegalArgumentException.class,()->new TeacherExcelReader().read(file));
    }
}
