package com.jcaa.usersmanagement.application.port.out;

import com.jcaa.usersmanagement.domain.model.ReportResult;
import java.time.LocalDate;

/** Puerto de salida: consultas de solo lectura del caso de estudio Nómina. */
public interface PayrollQueryPort {

  /** Empleados con el salario base más alto (contratos vigentes). */
  ReportResult findHighestBaseSalaries(int topN);

  /** Empleados con bonificación por antigüedad (trienios) en una nómina mensual. */
  ReportResult findSeniorityBonuses(int year, int month, int minTrienios);

  /** Empleados que hoy ocupan un cargo de jefatura o gerencia (level: JEFATURA, GERENCIA, TODOS). */
  ReportResult findCurrentLeadership(String level);

  /** Compensación por condiciones especiales (NOCTURNO, FESTIVO, TODOS) en una nómina mensual. */
  ReportResult findSpecialConditionCompensation(int year, int month, String type);

  /** Empleados con aumentos salariales desde una fecha y con un porcentaje mínimo. */
  ReportResult findSalaryIncreases(LocalDate since, double minPercentage);
}
