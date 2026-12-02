package com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.controller;

import com.jcaa.usersmanagement.application.port.in.ExportReportUseCase;
import com.jcaa.usersmanagement.application.port.in.NotifyReportGeneratedUseCase;
import com.jcaa.usersmanagement.application.port.in.PayrollReportQueriesUseCase;
import com.jcaa.usersmanagement.domain.enums.ExportFormat;
import com.jcaa.usersmanagement.domain.model.ExportedReport;
import com.jcaa.usersmanagement.domain.model.ReportResult;
import java.time.LocalDate;

/** Punto de entrada (consola) hacia los casos de uso de consultas, exportación y notificación. */
public final class PayrollReportController {

  private final PayrollReportQueriesUseCase queries;
  private final ExportReportUseCase exportReport;
  private final NotifyReportGeneratedUseCase notifyReport;

  public PayrollReportController(
      final PayrollReportQueriesUseCase queries,
      final ExportReportUseCase exportReport,
      final NotifyReportGeneratedUseCase notifyReport) {
    this.queries = queries;
    this.exportReport = exportReport;
    this.notifyReport = notifyReport;
  }

  public ReportResult highestBaseSalaries(final int topN) {
    return queries.highestBaseSalaries(topN);
  }

  public ReportResult seniorityBonuses(final int year, final int month, final int minTrienios) {
    return queries.seniorityBonuses(year, month, minTrienios);
  }

  public ReportResult currentLeadership(final String level) {
    return queries.currentLeadership(level);
  }

  public ReportResult specialConditionCompensation(
      final int year, final int month, final String type) {
    return queries.specialConditionCompensation(year, month, type);
  }

  public ReportResult salaryIncreases(final LocalDate since, final double minPercentage) {
    return queries.salaryIncreases(since, minPercentage);
  }

  public ExportedReport export(final ReportResult result, final ExportFormat format) {
    return exportReport.execute(result, format);
  }

  public void notifyGenerated(final ExportedReport report, final String destinationEmail) {
    notifyReport.execute(report, destinationEmail);
  }
}
