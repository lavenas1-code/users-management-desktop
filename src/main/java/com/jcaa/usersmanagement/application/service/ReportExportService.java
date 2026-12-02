package com.jcaa.usersmanagement.application.service;

import com.jcaa.usersmanagement.application.port.in.ExportReportUseCase;
import com.jcaa.usersmanagement.application.port.out.ReportExportStrategy;
import com.jcaa.usersmanagement.domain.enums.ExportFormat;
import com.jcaa.usersmanagement.domain.exception.ReportExportException;
import com.jcaa.usersmanagement.domain.model.ExportedReport;
import com.jcaa.usersmanagement.domain.model.ReportResult;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Contexto del patrón Strategy: elige el exportador según el formato pedido. */
public final class ReportExportService implements ExportReportUseCase {

  private static final DateTimeFormatter FILE_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

  private final Map<ExportFormat, ReportExportStrategy> strategies = new EnumMap<>(ExportFormat.class);
  private final Path outputDirectory;

  public ReportExportService(
      final List<ReportExportStrategy> availableStrategies, final Path outputDirectory) {
    availableStrategies.forEach(strategy -> strategies.put(strategy.format(), strategy));
    this.outputDirectory = outputDirectory;
  }

  @Override
  public ExportedReport execute(final ReportResult result, final ExportFormat format) {
    final ReportExportStrategy strategy = strategies.get(format);
    if (strategy == null) {
      throw ReportExportException.becauseFormatNotSupported(format.label());
    }
    try {
      Files.createDirectories(outputDirectory);
    } catch (final IOException exception) {
      throw ReportExportException.becauseWriteFailed(format.label(), exception);
    }
    final String fileName =
        result.queryId() + "_" + LocalDateTime.now().format(FILE_STAMP) + "." + format.extension();
    final Path written = strategy.export(result, outputDirectory.resolve(fileName));
    return new ExportedReport(
        result.title(), format, written, result.rowCount(), LocalDateTime.now());
  }
}
