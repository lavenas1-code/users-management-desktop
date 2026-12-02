package com.jcaa.usersmanagement.infrastructure.adapter.export;

import com.jcaa.usersmanagement.application.port.out.ReportExportStrategy;
import com.jcaa.usersmanagement.domain.enums.ExportFormat;
import com.jcaa.usersmanagement.domain.exception.ReportExportException;
import com.jcaa.usersmanagement.domain.model.ReportResult;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/** Estrategia de exportación a Excel (.xlsx) con Apache POI. */
public final class ExcelReportExportStrategy implements ReportExportStrategy {

  @Override
  public ExportFormat format() {
    return ExportFormat.EXCEL;
  }

  @Override
  public Path export(final ReportResult result, final Path destination) {
    try (final XSSFWorkbook workbook = new XSSFWorkbook();
        final OutputStream out = Files.newOutputStream(destination)) {
      final Sheet sheet = workbook.createSheet("Resultado");
      final CellStyle headerStyle = headerStyle(workbook);

      int rowIndex = 0;
      sheet.createRow(rowIndex++).createCell(0).setCellValue(result.title());
      sheet.createRow(rowIndex++).createCell(0).setCellValue("Generado: " + result.generatedAt());
      for (final Map.Entry<String, String> filter : result.filters().entrySet()) {
        sheet
            .createRow(rowIndex++)
            .createCell(0)
            .setCellValue("Filtro " + filter.getKey() + ": " + filter.getValue());
      }
      rowIndex++;

      final Row header = sheet.createRow(rowIndex++);
      for (int i = 0; i < result.columns().size(); i++) {
        final Cell cell = header.createCell(i);
        cell.setCellValue(ReportColumnLabels.pretty(result.columns().get(i)));
        cell.setCellStyle(headerStyle);
      }
      for (final List<Object> values : result.rows()) {
        final Row row = sheet.createRow(rowIndex++);
        for (int i = 0; i < values.size(); i++) {
          if (values.get(i) != null) {
            writeValue(row.createCell(i), values.get(i));
          }
        }
      }
      for (int i = 0; i < result.columns().size(); i++) {
        sheet.autoSizeColumn(i);
      }
      workbook.write(out);
      return destination;
    } catch (final IOException exception) {
      throw ReportExportException.becauseWriteFailed(format().label(), exception);
    }
  }

  private static void writeValue(final Cell cell, final Object value) {
    if (value instanceof BigDecimal decimal) {
      cell.setCellValue(decimal.doubleValue());
    } else if (value instanceof Number number) {
      cell.setCellValue(number.doubleValue());
    } else {
      cell.setCellValue(value.toString());
    }
  }

  private static CellStyle headerStyle(final XSSFWorkbook workbook) {
    final Font font = workbook.createFont();
    font.setBold(true);
    final CellStyle style = workbook.createCellStyle();
    style.setFont(font);
    return style;
  }
}
