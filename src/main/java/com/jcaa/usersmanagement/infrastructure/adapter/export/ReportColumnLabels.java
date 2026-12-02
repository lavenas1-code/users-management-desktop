package com.jcaa.usersmanagement.infrastructure.adapter.export;

/** Convierte nombres de columna snake_case en encabezados legibles ("salario_base" -> "Salario base"). */
final class ReportColumnLabels {

  private ReportColumnLabels() {}

  static String pretty(final String column) {
    final String spaced = column.replace('_', ' ').trim();
    if (spaced.isEmpty()) {
      return spaced;
    }
    return Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
  }
}
