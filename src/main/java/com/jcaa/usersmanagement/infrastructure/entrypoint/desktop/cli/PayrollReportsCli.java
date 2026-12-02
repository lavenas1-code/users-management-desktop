package com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.cli;

import com.jcaa.usersmanagement.domain.enums.ExportFormat;
import com.jcaa.usersmanagement.domain.exception.EmailSenderException;
import com.jcaa.usersmanagement.domain.exception.ReportExportException;
import com.jcaa.usersmanagement.domain.model.ExportedReport;
import com.jcaa.usersmanagement.domain.model.ReportResult;
import com.jcaa.usersmanagement.infrastructure.adapter.persistence.exception.PayrollQueryException;
import com.jcaa.usersmanagement.infrastructure.adapter.persistence.exception.PersistenceException;
import com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.cli.io.ConsoleIO;
import com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.cli.io.ReportTablePrinter;
import com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.cli.menu.PayrollReportMenuOption;
import com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.controller.PayrollReportController;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Optional;

/** Submenú de consultas, exportación y notificación del caso Nómina. */
public final class PayrollReportsCli {

  private static final String MENU_BORDER = "  ==========================================";

  private final PayrollReportController controller;
  private final ConsoleIO console;
  private final ReportTablePrinter tablePrinter;
  private final String defaultNotificationEmail;
  private ExportedReport lastExport;

  public PayrollReportsCli(
      final PayrollReportController controller,
      final ConsoleIO console,
      final String defaultNotificationEmail) {
    this.controller = controller;
    this.console = console;
    this.tablePrinter = new ReportTablePrinter(console);
    this.defaultNotificationEmail = defaultNotificationEmail;
  }

  public void start() {
    boolean running = true;
    while (running) {
      printMenu();
      final int choice = console.readInt("\n  Opción: ");
      final Optional<PayrollReportMenuOption> option = PayrollReportMenuOption.fromNumber(choice);
      if (option.isEmpty()) {
        console.println("  Opción inválida. Intenta de nuevo.");
      } else if (option.get() == PayrollReportMenuOption.BACK) {
        running = false;
      } else {
        execute(option.get());
      }
    }
  }

  private void execute(final PayrollReportMenuOption option) {
    try {
      if (option == PayrollReportMenuOption.NOTIFY_LAST) {
        notifyLastExport();
        return;
      }
      final ReportResult result = runQuery(option);
      tablePrinter.print(result);
      offerExport(result);
    } catch (final PersistenceException exception) {
      console.println("  [BASE DE DATOS] No se pudo conectar con la base de datos remota.");
      console.println("  Detalle: " + rootMessage(exception));
      console.println("  Revisa la configuración y vuelve a intentarlo desde el menú.");
    } catch (final PayrollQueryException exception) {
      console.println("  [CONSULTA] " + exception.getMessage());
      console.println("  Detalle: " + rootMessage(exception));
    } catch (final IllegalArgumentException | DateTimeParseException exception) {
      console.println("  Dato inválido: " + exception.getMessage());
    }
  }

  private ReportResult runQuery(final PayrollReportMenuOption option) {
    return switch (option) {
      case HIGHEST_BASE_SALARY ->
          controller.highestBaseSalaries(console.readInt("  Cantidad de empleados (top N): "));
      case SENIORITY_BONUS ->
          controller.seniorityBonuses(
              console.readInt("  Año de la nómina (ej. 2026): "),
              console.readInt("  Mes de la nómina (1-12): "),
              console.readInt("  Mínimo de trienios (0 = todos): "));
      case LEADERSHIP ->
          controller.currentLeadership(
              console.readRequired("  Nivel [JEFATURA / GERENCIA / TODOS]: "));
      case SPECIAL_CONDITIONS ->
          controller.specialConditionCompensation(
              console.readInt("  Año de la nómina (ej. 2026): "),
              console.readInt("  Mes de la nómina (1-12): "),
              console.readRequired("  Tipo [NOCTURNO / FESTIVO / TODOS]: "));
      case SALARY_INCREASES -> {
        final LocalDate defaultSince = LocalDate.now().minusMonths(3);
        final String raw =
            console.readOptional("  Desde (YYYY-MM-DD) [Enter = " + defaultSince + "]: ");
        final LocalDate since = raw.isBlank() ? defaultSince : LocalDate.parse(raw);
        final String pct = console.readOptional("  Porcentaje mínimo de aumento [Enter = 0]: ");
        yield controller.salaryIncreases(since, pct.isBlank() ? 0 : Double.parseDouble(pct));
      }
      default -> throw new IllegalArgumentException("Opción no soportada.");
    };
  }

  // ---------------------------------------------------------------- export + email

  private void offerExport(final ReportResult result) {
    console.println();
    console.println("  Exportar resultado: [1] JSON  [2] Excel  [3] PDF  [0] No exportar");
    final int choice = console.readInt("  Formato: ");
    final Optional<ExportFormat> format = ExportFormat.fromOrdinalNumber(choice);
    if (format.isEmpty()) {
      return;
    }
    final ExportedReport exported;
    try {
      exported = controller.export(result, format.get());
    } catch (final ReportExportException exception) {
      console.println("  [EXPORTACIÓN] FALLÓ: " + exception.getMessage());
      return;
    }
    lastExport = exported;
    console.println("  [EXPORTACIÓN] OK -> " + exported.file().toAbsolutePath());

    final String answer = console.readOptional("  ¿Enviar notificación por correo? (s/n): ");
    if (answer.equalsIgnoreCase("s")) {
      sendNotification(exported);
    }
  }

  private void notifyLastExport() {
    if (lastExport == null) {
      console.println("  Aún no has exportado ningún reporte en esta sesión.");
      return;
    }
    sendNotification(lastExport);
  }

  private void sendNotification(final ExportedReport exported) {
    final String prompt =
        defaultNotificationEmail.isBlank()
            ? "  Correo de destino: "
            : "  Correo de destino [Enter = " + defaultNotificationEmail + "]: ";
    final String typed = console.readOptional(prompt);
    final String destination = typed.isBlank() ? defaultNotificationEmail : typed;
    try {
      controller.notifyGenerated(exported, destination);
      console.println("  [NOTIFICACIÓN] ENVIADA a " + destination);
    } catch (final EmailSenderException exception) {
      console.println("  [NOTIFICACIÓN] FALLÓ: " + exception.getMessage());
      console.println("  El archivo se conserva en: " + exported.file().toAbsolutePath());
      console.println("  Puedes reintentar con la opción 6 del menú.");
    } catch (final IllegalArgumentException exception) {
      console.println("  [NOTIFICACIÓN] No enviada: " + exception.getMessage());
    }
  }

  private static String rootMessage(final Throwable throwable) {
    Throwable current = throwable;
    while (current.getCause() != null) {
      current = current.getCause();
    }
    return current.getMessage();
  }

  private void printMenu() {
    console.println();
    console.println(MENU_BORDER);
    console.println("    Consultas y Reportes de Nómina");
    console.println(MENU_BORDER);
    for (final PayrollReportMenuOption option : PayrollReportMenuOption.values()) {
      console.printf("    [%d] %s%n", option.getNumber(), option.getDescription());
    }
    console.println(MENU_BORDER);
  }
}
