package com.jcaa.usersmanagement.infrastructure.adapter.export;

import com.jcaa.usersmanagement.application.port.out.ReportExportStrategy;
import com.jcaa.usersmanagement.domain.enums.ExportFormat;
import com.jcaa.usersmanagement.domain.exception.ReportExportException;
import com.jcaa.usersmanagement.domain.model.ReportResult;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/** Estrategia de exportación a PDF (tabla en hoja horizontal) con OpenPDF. */
public final class PdfReportExportStrategy implements ReportExportStrategy {

  private static final Font TITLE_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
  private static final Font META_FONT = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY);
  private static final Font HEADER_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
  private static final Font CELL_FONT = FontFactory.getFont(FontFactory.HELVETICA, 9);
  private static final Color HEADER_BACKGROUND = new Color(0x2F, 0x4F, 0x6F);

  @Override
  public ExportFormat format() {
    return ExportFormat.PDF;
  }

  @Override
  public Path export(final ReportResult result, final Path destination) {
    final Document document = new Document(PageSize.A4.rotate(), 36, 36, 36, 36);
    try (final OutputStream out = Files.newOutputStream(destination)) {
      PdfWriter.getInstance(document, out);
      document.open();
      document.add(new Paragraph(result.title(), TITLE_FONT));
      document.add(new Paragraph("Generado: " + result.generatedAt(), META_FONT));
      for (final Map.Entry<String, String> filter : result.filters().entrySet()) {
        document.add(new Paragraph("Filtro " + filter.getKey() + ": " + filter.getValue(), META_FONT));
      }
      document.add(
          new Paragraph("Total de registros: " + result.rowCount() + "\n\n", META_FONT));
      document.add(buildTable(result));
      document.close();
      return destination;
    } catch (final IOException | DocumentException exception) {
      throw ReportExportException.becauseWriteFailed(format().label(), exception);
    }
  }

  private static PdfPTable buildTable(final ReportResult result) {
    final PdfPTable table = new PdfPTable(result.columns().size());
    table.setWidthPercentage(100);
    for (final String column : result.columns()) {
      final PdfPCell cell = new PdfPCell(new Phrase(ReportColumnLabels.pretty(column), HEADER_FONT));
      cell.setBackgroundColor(HEADER_BACKGROUND);
      cell.setPadding(5);
      table.addCell(cell);
    }
    for (final List<Object> row : result.rows()) {
      for (final Object value : row) {
        final PdfPCell cell =
            new PdfPCell(new Phrase(value == null ? "" : value.toString(), CELL_FONT));
        cell.setPadding(4);
        if (value instanceof Number) {
          cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        }
        table.addCell(cell);
      }
    }
    table.setHeaderRows(1);
    return table;
  }
}
