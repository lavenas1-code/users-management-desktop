package com.jcaa.usersmanagement.application.service;

import com.jcaa.usersmanagement.application.port.in.PayrollReportQueriesUseCase;
import com.jcaa.usersmanagement.application.port.out.PayrollQueryPort;
import com.jcaa.usersmanagement.domain.model.ReportResult;
import java.time.LocalDate;
import java.util.Set;

/** Valida los filtros recibidos y delega la consulta al puerto de salida. */
public final class PayrollReportQueryService implements PayrollReportQueriesUseCase {

  private static final Set<String> LEADERSHIP_LEVELS = Set.of("JEFATURA", "GERENCIA", "TODOS");
  private static final Set<String> SPECIAL_TYPES = Set.of("NOCTURNO", "FESTIVO", "TODOS");

  private final PayrollQueryPort queryPort;

  public PayrollReportQueryService(final PayrollQueryPort queryPort) {
    this.queryPort = queryPort;
  }

  @Override
  public ReportResult highestBaseSalaries(final int topN) {
    if (topN < 1 || topN > 100) {
      throw new IllegalArgumentException("La cantidad (top N) debe estar entre 1 y 100.");
    }
    return queryPort.findHighestBaseSalaries(topN);
  }

  @Override
  public ReportResult seniorityBonuses(final int year, final int month, final int minTrienios) {
    validatePeriod(year, month);
    if (minTrienios < 0 || minTrienios > 20) {
      throw new IllegalArgumentException("El mínimo de trienios debe estar entre 0 y 20.");
    }
    return queryPort.findSeniorityBonuses(year, month, minTrienios);
  }

  @Override
  public ReportResult currentLeadership(final String level) {
    final String normalized = normalize(level);
    if (!LEADERSHIP_LEVELS.contains(normalized)) {
      throw new IllegalArgumentException("Nivel inválido. Use JEFATURA, GERENCIA o TODOS.");
    }
    return queryPort.findCurrentLeadership(normalized);
  }

  @Override
  public ReportResult specialConditionCompensation(
      final int year, final int month, final String type) {
    validatePeriod(year, month);
    final String normalized = normalize(type);
    if (!SPECIAL_TYPES.contains(normalized)) {
      throw new IllegalArgumentException("Tipo inválido. Use NOCTURNO, FESTIVO o TODOS.");
    }
    return queryPort.findSpecialConditionCompensation(year, month, normalized);
  }

  @Override
  public ReportResult salaryIncreases(final LocalDate since, final double minPercentage) {
    if (since == null) {
      throw new IllegalArgumentException("La fecha desde es obligatoria.");
    }
    if (minPercentage < 0 || minPercentage > 100) {
      throw new IllegalArgumentException("El porcentaje mínimo debe estar entre 0 y 100.");
    }
    return queryPort.findSalaryIncreases(since, minPercentage);
  }

  private static void validatePeriod(final int year, final int month) {
    if (year < 2000 || year > 2100) {
      throw new IllegalArgumentException("El año debe estar entre 2000 y 2100.");
    }
    if (month < 1 || month > 12) {
      throw new IllegalArgumentException("El mes debe estar entre 1 y 12.");
    }
  }

  private static String normalize(final String value) {
    return value == null ? "" : value.trim().toUpperCase();
  }
}
