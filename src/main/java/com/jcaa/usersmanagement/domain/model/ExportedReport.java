package com.jcaa.usersmanagement.domain.model;

import com.jcaa.usersmanagement.domain.enums.ExportFormat;
import java.nio.file.Path;
import java.time.LocalDateTime;

/** Archivo generado a partir de un {@link ReportResult}. */
public record ExportedReport(
    String queryTitle,
    ExportFormat format,
    Path file,
    int recordCount,
    LocalDateTime generatedAt) {}
