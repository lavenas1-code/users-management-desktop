package com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.cli.io;

import com.jcaa.usersmanagement.domain.model.ReportResult;
import java.util.ArrayList;
import java.util.List;

/** Imprime un {@link ReportResult} como tabla de texto en la consola. */
public final class ReportTablePrinter {

  private static final int MAX_COLUMN_WIDTH = 32;

  private final ConsoleIO console;

  public ReportTablePrinter(final ConsoleIO console) {
    this.console = console;
  }

  public void print(final ReportResult result) {
    console.println();
    console.println("  " + result.title());
    result.filters().forEach((name, value) -> console.println("  Filtro " + name + " = " + value));
    if (result.rowCount() == 0) {
      console.println("  (La consulta no devolvió registros.)");
      return;
    }
    final List<Integer> widths = computeWidths(result);
    printRow(result.columns(), widths);
    console.println("  " + "-".repeat(widths.stream().mapToInt(w -> w + 3).sum()));
    for (final List<Object> row : result.rows()) {
      final List<String> cells = new ArrayList<>();
      row.forEach(value -> cells.add(value == null ? "" : value.toString()));
      printRow(cells, widths);
    }
    console.printf("%n  Total: %d registro(s)%n", result.rowCount());
  }

  private static List<Integer> computeWidths(final ReportResult result) {
    final List<Integer> widths = new ArrayList<>();
    for (int i = 0; i < result.columns().size(); i++) {
      int width = result.columns().get(i).length();
      for (final List<Object> row : result.rows()) {
        final Object value = row.get(i);
        width = Math.max(width, value == null ? 0 : value.toString().length());
      }
      widths.add(Math.min(width, MAX_COLUMN_WIDTH));
    }
    return widths;
  }

  private void printRow(final List<String> cells, final List<Integer> widths) {
    final StringBuilder line = new StringBuilder("  ");
    for (int i = 0; i < cells.size(); i++) {
      final String cell = cells.get(i);
      final String cut =
          cell.length() > widths.get(i) ? cell.substring(0, widths.get(i) - 1) + "…" : cell;
      line.append(String.format("%-" + widths.get(i) + "s | ", cut));
    }
    console.println(line.toString());
  }
}
