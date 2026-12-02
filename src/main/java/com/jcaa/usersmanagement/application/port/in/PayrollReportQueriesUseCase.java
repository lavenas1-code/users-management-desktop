package com.jcaa.usersmanagement.application.port.in;

import com.jcaa.usersmanagement.domain.model.ReportResult;
import java.time.LocalDate;

/** Casos de uso de consulta del caso de estudio Nómina. */
public interface PayrollReportQueriesUseCase {

  ReportResult highestBaseSalaries(int topN);

  ReportResult seniorityBonuses(int year, int month, int minTrienios);

  ReportResult currentLeadership(String level);

  ReportResult specialConditionCompensation(int year, int month, String type);

  ReportResult salaryIncreases(LocalDate since, double minPercentage);
}
