package learning.excel;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

public class TeacherExcelReader {
    public static final String[] HEADERS = {"教师编号", "姓名", "手机号"};
    public static class Teacher {
        public final String id, name, phone;
        public Teacher(String id, String name, String phone) { this.id=id; this.name=name; this.phone=phone; }
    }
    public static class RowError {
        public final int row;
        public final String field, message;
        public RowError(int row, String field, String message) { this.row=row; this.field=field; this.message=message; }
        @Override public String toString() { return "第"+row+"行 ["+field+"] "+message; }
    }
    public static class Report {
        public int dataRows;
        public final List<Teacher> valid = new ArrayList<>();
        public final List<RowError> errors = new ArrayList<>();
        public boolean canImport() { return dataRows > 0 && errors.isEmpty(); }
    }

    public Report read(Path path) throws IOException {
        if (Files.size(path)>1024*1024) { throw new IllegalArgumentException("本课只支持1MB以内文件"); }
        try (InputStream input=Files.newInputStream(path); XSSFWorkbook workbook=new XSSFWorkbook(input)) {
            return validate(workbook);
        }
    }

    public Report validate(Workbook workbook) {
        if(workbook.getNumberOfSheets()!=1) { throw new IllegalArgumentException("只允许一个工作表"); }
        Sheet sheet=workbook.getSheetAt(0);
        if(sheet.getLastRowNum()>100) { throw new IllegalArgumentException("最多读取表头后的100行"); }
        Row header=sheet.getRow(0);
        if(header==null || header.getLastCellNum()!=3) { throw new IllegalArgumentException("表头必须是教师编号、姓名、手机号三列"); }
        for(int c=0;c<3;c++) {
            if(!HEADERS[c].equals(text(header.getCell(c)))) { throw new IllegalArgumentException("表头第"+(c+1)+"列应为"+HEADERS[c]); }
        }
        Report report=new Report();
        Map<String,List<Integer>> seen=new HashMap<>();
        for(int r=1;r<=sheet.getLastRowNum();r++) {
            Row row=sheet.getRow(r);
            if(blankRow(row)) { continue; }
            report.dataRows++;
            int startErrors=report.errors.size();
            String[] values=new String[3];
            for(int c=0;c<3;c++) {
                Cell cell=row.getCell(c);
                values[c]=text(cell);
                if(cell!=null && cell.getCellType()!=CellType.STRING && cell.getCellType()!=CellType.BLANK) {
                    report.errors.add(new RowError(r+1,HEADERS[c],"请使用文本单元格，不接受数字、公式或其他类型"));
                } else if(values[c].isEmpty()) {
                    report.errors.add(new RowError(r+1,HEADERS[c],"不能为空"));
                }
            }
            if(row.getLastCellNum()>3) { report.errors.add(new RowError(r+1,"列数","存在模板之外的列")); }
            if(!values[0].isEmpty() && !values[0].matches("[1-9][0-9]{0,9}")) { report.errors.add(new RowError(r+1,HEADERS[0],"应为1到10位正整数文本")); }
            if(values[1].length()>20) { report.errors.add(new RowError(r+1,HEADERS[1],"最多20个字符")); }
            if(!values[2].isEmpty() && !values[2].matches("1[3-9][0-9]{9}")) { report.errors.add(new RowError(r+1,HEADERS[2],"手机号格式应为11位数字")); }
            if(!values[0].isEmpty()) { seen.computeIfAbsent(values[0],key -> new ArrayList<>()).add(r+1); }
            if(report.errors.size()==startErrors) { report.valid.add(new Teacher(values[0],values[1],values[2])); }
        }
        Set<String> duplicateIds=new HashSet<>();
        seen.forEach((id,rows) -> { if(rows.size()>1) { duplicateIds.add(id); for(int row:rows) { report.errors.add(new RowError(row,HEADERS[0],"文件内编号重复，出现行："+rows)); } } });
        report.valid.removeIf(teacher -> duplicateIds.contains(teacher.id));
        report.errors.sort(Comparator.comparingInt(error -> error.row));
        if(report.dataRows==0) { report.errors.add(new RowError(2,"数据","没有可导入的数据行")); }
        return report;
    }
    private String text(Cell cell) {
        return cell!=null && cell.getCellType()==CellType.STRING ? cell.getStringCellValue().trim() : "";
    }
    private boolean blankRow(Row row) {
        if(row==null) { return true; }
        for(Cell cell:row) {
            if(cell.getCellType()!=CellType.BLANK && !(cell.getCellType()==CellType.STRING && cell.getStringCellValue().trim().isEmpty())) { return false; }
        }
        return true;
    }
}
