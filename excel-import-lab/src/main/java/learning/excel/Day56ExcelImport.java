package learning.excel;

import java.nio.file.*;
import java.io.OutputStream;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

public class Day56ExcelImport {
    public static void main(String[] args) throws Exception {
        Path path;
        if(args.length==0) {
            path=Files.createTempFile("day56-teachers-", ".xlsx");
            sample(path);
            System.out.println("合成练习文件："+path);
        } else if(args.length==1) { path=Paths.get(args[0]); }
        else { throw new IllegalArgumentException("传一个xlsx路径，或不传参数生成演示文件"); }
        TeacherExcelReader.Report report=new TeacherExcelReader().read(path);
        System.out.println("数据行="+report.dataRows+"，通过校验行="+report.valid.size()+"，错误条数="+report.errors.size());
        report.errors.forEach(System.out::println);
        System.out.println("整批可导入="+report.canImport()+"；本课只预检，不写数据库");
    }
    public static void sample(Path path) throws Exception {
        try(XSSFWorkbook workbook=new XSSFWorkbook(); OutputStream output=Files.newOutputStream(path)) {
            Sheet sheet=workbook.createSheet("教师");
            String[][] data={TeacherExcelReader.HEADERS,{"10001","张老师","13800000001"},
                    {"10002","","13800000002"},{"10001","重复老师","13800000003"},{"10003","王老师","abc"},
                    {"10004","李老师","13900000004"}};
            for(int r=0;r<data.length;r++) { Row row=sheet.createRow(r); for(int c=0;c<3;c++) { row.createCell(c).setCellValue(data[r][c]); } }
            for(int c=0;c<3;c++) { sheet.setColumnWidth(c,22*256); }
            workbook.write(output);
        }
    }
}
