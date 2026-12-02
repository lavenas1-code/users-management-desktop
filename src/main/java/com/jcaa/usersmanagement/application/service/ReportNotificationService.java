package com.jcaa.usersmanagement.application.service;

import com.jcaa.usersmanagement.application.port.in.NotifyReportGeneratedUseCase;
import com.jcaa.usersmanagement.application.port.out.EmailSenderPort;
import com.jcaa.usersmanagement.domain.exception.EmailSenderException;
import com.jcaa.usersmanagement.domain.model.EmailDestinationModel;
import com.jcaa.usersmanagement.domain.model.ExportedReport;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

/**
 * Notifica por correo que se generó un reporte. El mensaje incluye únicamente el nombre de la
 * consulta, la fecha, el formato y la cantidad de registros (nunca credenciales ni datos
 * personales).
 */
public final class ReportNotificationService implements NotifyReportGeneratedUseCase {

  private static final String TEMPLATE_PATH = "/templates/report-generated.html";
  private static final String SUBJECT_PREFIX = "Reporte de nómina generado: ";
  private static final String RECIPIENT_NAME = "Equipo de nómina";
  private static final Pattern EMAIL =
      Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
  private static final DateTimeFormatter DATE_FORMAT =
      DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

  private final EmailSenderPort emailSenderPort;

  public ReportNotificationService(final EmailSenderPort emailSenderPort) {
    this.emailSenderPort = emailSenderPort;
  }

  @Override
  public void execute(final ExportedReport report, final String destinationEmail) {
    if (destinationEmail == null || !EMAIL.matcher(destinationEmail.trim()).matches()) {
      throw new IllegalArgumentException("El correo de destino no es válido.");
    }
    final String body =
        loadTemplate()
            .replace("{{query}}", escape(report.queryTitle()))
            .replace("{{date}}", report.generatedAt().format(DATE_FORMAT))
            .replace("{{format}}", report.format().label())
            .replace("{{count}}", String.valueOf(report.recordCount()));
    emailSenderPort.send(
        new EmailDestinationModel(
            destinationEmail.trim(), RECIPIENT_NAME, SUBJECT_PREFIX + report.queryTitle(), body));
  }

  private String loadTemplate() {
    try (InputStream in = getClass().getResourceAsStream(TEMPLATE_PATH)) {
      if (in == null) {
        throw EmailSenderException.becauseSendFailed(
            new IllegalStateException("Template not found: " + TEMPLATE_PATH));
      }
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    } catch (final IOException exception) {
      throw EmailSenderException.becauseSendFailed(exception);
    }
  }

  private static String escape(final String text) {
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }
}
