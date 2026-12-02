package com.jcaa.usersmanagement.infrastructure.adapter.export;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.jcaa.usersmanagement.application.port.out.ReportExportStrategy;
import com.jcaa.usersmanagement.domain.enums.ExportFormat;
import com.jcaa.usersmanagement.domain.exception.ReportExportException;
import com.jcaa.usersmanagement.domain.model.ReportResult;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/** Estrategia de exportación a JSON. */
public final class JsonReportExportStrategy implements ReportExportStrategy {

  private final Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().serializeNulls().create();

  @Override
  public ExportFormat format() {
    return ExportFormat.JSON;
  }

  @Override
  public Path export(final ReportResult result, final Path destination) {
    final JsonObject root = new JsonObject();
    root.addProperty("consulta", result.title());
    root.addProperty("generado", result.generatedAt().toString());
    final JsonObject filters = new JsonObject();
    result.filters().forEach(filters::addProperty);
    root.add("filtros", filters);
    root.addProperty("total_registros", result.rowCount());

    final JsonArray data = new JsonArray();
    for (final List<Object> row : result.rows()) {
      final JsonObject item = new JsonObject();
      for (int i = 0; i < result.columns().size(); i++) {
        final Object value = row.get(i);
        if (value == null) {
          item.add(result.columns().get(i), JsonNull.INSTANCE);
        } else if (value instanceof Number number) {
          item.addProperty(result.columns().get(i), number);
        } else {
          item.addProperty(result.columns().get(i), value.toString());
        }
      }
      data.add(item);
    }
    root.add("datos", data);

    try (final Writer writer = Files.newBufferedWriter(destination, StandardCharsets.UTF_8)) {
      gson.toJson(root, writer);
      return destination;
    } catch (final IOException exception) {
      throw ReportExportException.becauseWriteFailed(format().label(), exception);
    }
  }
}
