package com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.cli.menu;

import java.util.Optional;

public enum PayrollReportMenuOption {
  HIGHEST_BASE_SALARY(1, "Q1 - Empleados con el salario base más alto"),
  SENIORITY_BONUS(2, "Q2 - Empleados con bonificación por antigüedad (trienios)"),
  LEADERSHIP(3, "Q3 - Empleados en cargo de jefatura o gerencia"),
  SPECIAL_CONDITIONS(4, "Q4 - Compensación por condiciones especiales (nocturno/festivo)"),
  SALARY_INCREASES(5, "Q5 - Empleados con aumentos salariales recientes"),
  NOTIFY_LAST(6, "Enviar notificación por correo del último reporte exportado"),
  BACK(0, "Volver al menú principal");

  private final int number;
  private final String description;

  PayrollReportMenuOption(final int number, final String description) {
    this.number = number;
    this.description = description;
  }

  public int getNumber() {
    return number;
  }

  public String getDescription() {
    return description;
  }

  public static Optional<PayrollReportMenuOption> fromNumber(final int number) {
    for (final PayrollReportMenuOption option : values()) {
      if (option.number == number) {
        return Optional.of(option);
      }
    }
    return Optional.empty();
  }
}
