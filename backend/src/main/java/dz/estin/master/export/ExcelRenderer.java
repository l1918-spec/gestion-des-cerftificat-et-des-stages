package dz.estin.master.export;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

@Component
public class ExcelRenderer {

    private static final int COLUMN_WIDTH = 22 * 256;

    public byte[] render(TabularReport report) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(report.sheetName());
            CellStyle titleStyle = boldStyle(workbook, false);
            CellStyle headerStyle = boldStyle(workbook, true);
            int rowIndex = 0;
            Row titleRow = sheet.createRow(rowIndex++);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue(report.title());
            titleCell.setCellStyle(titleStyle);
            for (Map.Entry<String, String> entry : report.summary().entrySet()) {
                Row summaryRow = sheet.createRow(rowIndex++);
                summaryRow.createCell(0).setCellValue(entry.getKey());
                summaryRow.createCell(1).setCellValue(entry.getValue());
            }
            rowIndex++;
            int headerRowIndex = rowIndex;
            Row headerRow = sheet.createRow(rowIndex++);
            List<String> headers = report.headers();
            for (int i = 0; i < headers.size(); i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers.get(i));
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, COLUMN_WIDTH);
            }
            for (List<Object> values : report.rows()) {
                Row row = sheet.createRow(rowIndex++);
                for (int i = 0; i < values.size(); i++) {
                    writeCell(row.createCell(i), values.get(i));
                }
            }
            sheet.createFreezePane(0, headerRowIndex + 1);
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private static void writeCell(Cell cell, Object value) {
        if (value == null) {
            cell.setBlank();
        } else if (value instanceof Number number) {
            cell.setCellValue(number.doubleValue());
        } else if (value instanceof Boolean bool) {
            cell.setCellValue(bool ? "Oui" : "Non");
        } else {
            cell.setCellValue(value.toString());
        }
    }

    private static CellStyle boldStyle(XSSFWorkbook workbook, boolean filled) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        if (filled) {
            style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        }
        return style;
    }
}
