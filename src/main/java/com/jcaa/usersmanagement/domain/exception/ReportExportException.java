package com.jcaa.usersmanagement.domain.exception;

public final class ReportExportException extends DomainException {

  private ReportExportException(final String message, final Throwable cause) {
    super(message, cause);
  }

  public static ReportExportException becauseWriteFailed(
      final String format, final Throwable cause) {
    return new ReportExportException(
        String.format("No se pudo exportar el reporte en formato %s: %s", format, cause.getMessage()),
        cause);
  }

  public static ReportExportException becauseFormatNotSupported(final String format) {
    return new ReportExportException(
        String.format("No existe un exportador registrado para el formato %s.", format), null);
  }
}
