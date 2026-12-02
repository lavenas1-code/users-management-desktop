package com.jcaa.usersmanagement.application.port.in;

import com.jcaa.usersmanagement.domain.enums.ExportFormat;
import com.jcaa.usersmanagement.domain.model.ExportedReport;
import com.jcaa.usersmanagement.domain.model.ReportResult;

public interface ExportReportUseCase {
  ExportedReport execute(ReportResult result, ExportFormat format);
}
