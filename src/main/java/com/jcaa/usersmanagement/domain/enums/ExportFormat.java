package com.jcaa.usersmanagement.domain.enums;

import java.util.Optional;

/** Formatos en los que se puede exportar el resultado de una consulta. */
public enum ExportFormat {
  JSON("json", "JSON"),
  EXCEL("xlsx", "Excel"),
  PDF("pdf", "PDF");

  private final String extension;
  private final String label;

  ExportFormat(final String extension, final String label) {
    this.extension = extension;
    this.label = label;
  }

  public String extension() {
    return extension;
  }

  public String label() {
    return label;
  }

  public static Optional<ExportFormat> fromOrdinalNumber(final int number) {
    final ExportFormat[] all = values();
    if (number < 1 || number > all.length) {
      return Optional.empty();
    }
    return Optional.of(all[number - 1]);
  }
}
