package com.jcaa.usersmanagement.application.port.out;

import com.jcaa.usersmanagement.domain.enums.ExportFormat;
import com.jcaa.usersmanagement.domain.model.ReportResult;
import java.nio.file.Path;

/**
 * Contrato común del patrón Strategy: cada implementación sabe transformar un {@link ReportResult}
 * en un archivo de UN formato concreto (JSON, Excel o PDF).
 */
public interface ReportExportStrategy {

  /** Formato que esta estrategia produce. */
  ExportFormat format();

  /** Escribe el resultado en {@code destination} y devuelve la ruta escrita. */
  Path export(ReportResult result, Path destination);
}
