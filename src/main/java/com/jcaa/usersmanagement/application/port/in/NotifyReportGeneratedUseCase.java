package com.jcaa.usersmanagement.application.port.in;

import com.jcaa.usersmanagement.domain.model.ExportedReport;

public interface NotifyReportGeneratedUseCase {
  void execute(ExportedReport report, String destinationEmail);
}
