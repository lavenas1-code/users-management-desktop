package com.jcaa.usersmanagement.domain.model;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Resultado tabular de una consulta del caso de estudio (Nómina). Es independiente del formato de
 * salida: cada estrategia de exportación lo transforma en un archivo.
 *
 * @param queryId identificador corto de la consulta (se usa en el nombre del archivo)
 * @param title nombre legible de la consulta
 * @param filters filtros con los que se ejecutó (nombre -> valor)
 * @param columns nombres de columna (snake_case)
 * @param rows filas; cada valor es String, Number o null
 * @param generatedAt momento en que se ejecutó la consulta
 */
public record ReportResult(
    String queryId,
    String title,
    Map<String, String> filters,
    List<String> columns,
    List<List<Object>> rows,
    LocalDateTime generatedAt) {

  public int rowCount() {
    return rows.size();
  }
}
