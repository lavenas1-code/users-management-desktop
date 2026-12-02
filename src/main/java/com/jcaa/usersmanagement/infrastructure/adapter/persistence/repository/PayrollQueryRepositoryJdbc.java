package com.jcaa.usersmanagement.infrastructure.adapter.persistence.repository;

import com.jcaa.usersmanagement.application.port.out.PayrollQueryPort;
import com.jcaa.usersmanagement.domain.model.ReportResult;
import com.jcaa.usersmanagement.infrastructure.adapter.persistence.exception.PayrollQueryException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Adaptador de salida JDBC (sin ORM) para las consultas del caso Nómina. Todos los valores que
 * ingresa el usuario viajan como parámetros de un {@link PreparedStatement}.
 */
public final class PayrollQueryRepositoryJdbc implements PayrollQueryPort {

  /** Q1 - Empleados con el salario base más alto (agregación MAX / COUNT / GROUP_CONCAT). */
  private static final String SQL_HIGHEST_BASE_SALARY =
      "SELECT e.id AS documento, "
          + "CONCAT(e.first_name, ' ', e.last_name) AS empleado, "
          + "GROUP_CONCAT(DISTINCT cat.name ORDER BY cat.name SEPARATOR ', ') AS categorias, "
          + "MAX(cat.base_salary) AS salario_base, "
          + "COUNT(c.id) AS contratos_activos "
          + "FROM employees e "
          + "JOIN contracts c ON c.employee_id = e.id "
          + "JOIN categories cat ON cat.id = c.category_id "
          + "WHERE e.status = 'ACTIVE' "
          + "AND c.start_date <= CURRENT_DATE "
          + "AND (c.end_date IS NULL OR c.end_date >= CURRENT_DATE) "
          + "GROUP BY e.id, e.first_name, e.last_name "
          + "ORDER BY salario_base DESC, empleado ASC "
          + "LIMIT ?";

  /** Q2 - Bonificación por antigüedad (trienios) en una nómina mensual. */
  private static final String SQL_SENIORITY_BONUS =
      "SELECT e.id AS documento, "
          + "CONCAT(e.first_name, ' ', e.last_name) AS empleado, "
          + "TIMESTAMPDIFF(YEAR, (SELECT MIN(c.start_date) FROM contracts c "
          + "WHERE c.employee_id = e.id), p.issued_at) AS antiguedad_anios, "
          + "SUM(pl.quantity) AS trienios, "
          + "SUM(pl.amount) AS total_bonificacion "
          + "FROM payrolls p "
          + "JOIN employees e ON e.id = p.employee_id "
          + "JOIN payroll_lines pl ON pl.payroll_id = p.id AND pl.concept_type = 'TRIENIO' "
          + "WHERE p.period_year = ? AND p.period_month = ? "
          + "GROUP BY e.id, e.first_name, e.last_name, p.issued_at "
          + "HAVING SUM(pl.quantity) >= ? "
          + "ORDER BY total_bonificacion DESC, empleado ASC";

  /** Q3 - Empleados que hoy ocupan un cargo de jefatura o gerencia. */
  private static final String SQL_CURRENT_LEADERSHIP =
      "SELECT e.id AS documento, "
          + "CONCAT(e.first_name, ' ', e.last_name) AS empleado, "
          + "cg.name AS cargo, cg.level AS nivel, "
          + "ec.start_date AS desde, "
          + "cg.monthly_complement AS complemento_mensual "
          + "FROM employee_cargos ec "
          + "JOIN employees e ON e.id = ec.employee_id "
          + "JOIN cargos cg ON cg.id = ec.cargo_id "
          + "WHERE cg.level IN ('JEFATURA', 'GERENCIA') "
          + "AND (? = 'TODOS' OR cg.level = ?) "
          + "AND ec.start_date <= CURRENT_DATE "
          + "AND (ec.end_date IS NULL OR ec.end_date >= CURRENT_DATE) "
          + "ORDER BY cg.level DESC, empleado ASC";

  /** Q4 - Compensación por condiciones especiales (turno nocturno / festivo) con agregación. */
  private static final String SQL_SPECIAL_COMPENSATION =
      "SELECT e.id AS documento, "
          + "CONCAT(e.first_name, ' ', e.last_name) AS empleado, "
          + "SUM(CASE WHEN pl.concept_type = 'NOCTURNO' THEN pl.amount ELSE 0 END) AS total_nocturno, "
          + "SUM(CASE WHEN pl.concept_type = 'FESTIVO' THEN pl.amount ELSE 0 END) AS total_festivo, "
          + "SUM(pl.amount) AS total_compensacion "
          + "FROM payrolls p "
          + "JOIN employees e ON e.id = p.employee_id "
          + "JOIN payroll_lines pl ON pl.payroll_id = p.id "
          + "WHERE p.period_year = ? AND p.period_month = ? "
          + "AND pl.concept_type IN ('NOCTURNO', 'FESTIVO') "
          + "AND (? = 'TODOS' OR pl.concept_type = ?) "
          + "GROUP BY e.id, e.first_name, e.last_name "
          + "ORDER BY total_compensacion DESC, empleado ASC";

  /** Q5 - Aumentos salariales desde una fecha, con porcentaje mínimo. */
  private static final String SQL_SALARY_INCREASES =
      "SELECT e.id AS documento, "
          + "CONCAT(e.first_name, ' ', e.last_name) AS empleado, "
          + "COUNT(sa.id) AS aumentos, "
          + "SUM(sa.new_salary - sa.previous_salary) AS incremento_total, "
          + "ROUND(AVG((sa.new_salary - sa.previous_salary) / sa.previous_salary * 100), 2) "
          + "AS porcentaje_promedio, "
          + "MAX(sa.adjustment_date) AS ultimo_aumento "
          + "FROM salary_adjustments sa "
          + "JOIN employees e ON e.id = sa.employee_id "
          + "WHERE sa.adjustment_date >= ? "
          + "AND sa.new_salary > sa.previous_salary "
          + "AND (sa.new_salary - sa.previous_salary) / sa.previous_salary * 100 >= ? "
          + "GROUP BY e.id, e.first_name, e.last_name "
          + "ORDER BY incremento_total DESC, empleado ASC";

  private final Connection connection;

  public PayrollQueryRepositoryJdbc(final Connection connection) {
    this.connection = connection;
  }

  @Override
  public ReportResult findHighestBaseSalaries(final int topN) {
    final Map<String, String> filters = new LinkedHashMap<>();
    filters.put("top_n", String.valueOf(topN));
    return run(
        "salario_base_mas_alto",
        "Empleados con el salario base más alto",
        filters,
        SQL_HIGHEST_BASE_SALARY,
        statement -> statement.setInt(1, topN));
  }

  @Override
  public ReportResult findSeniorityBonuses(final int year, final int month, final int minTrienios) {
    final Map<String, String> filters = new LinkedHashMap<>();
    filters.put("anio", String.valueOf(year));
    filters.put("mes", String.valueOf(month));
    filters.put("minimo_trienios", String.valueOf(minTrienios));
    return run(
        "bonificacion_antiguedad",
        "Empleados con bonificación por antigüedad",
        filters,
        SQL_SENIORITY_BONUS,
        statement -> {
          statement.setInt(1, year);
          statement.setInt(2, month);
          statement.setInt(3, minTrienios);
        });
  }

  @Override
  public ReportResult findCurrentLeadership(final String level) {
    final Map<String, String> filters = new LinkedHashMap<>();
    filters.put("nivel", level);
    return run(
        "cargos_jefatura_gerencia",
        "Empleados en cargo de jefatura o gerencia",
        filters,
        SQL_CURRENT_LEADERSHIP,
        statement -> {
          statement.setString(1, level);
          statement.setString(2, level);
        });
  }

  @Override
  public ReportResult findSpecialConditionCompensation(
      final int year, final int month, final String type) {
    final Map<String, String> filters = new LinkedHashMap<>();
    filters.put("anio", String.valueOf(year));
    filters.put("mes", String.valueOf(month));
    filters.put("tipo", type);
    return run(
        "compensacion_condiciones_especiales",
        "Compensación por condiciones especiales",
        filters,
        SQL_SPECIAL_COMPENSATION,
        statement -> {
          statement.setInt(1, year);
          statement.setInt(2, month);
          statement.setString(3, type);
          statement.setString(4, type);
        });
  }

  @Override
  public ReportResult findSalaryIncreases(final LocalDate since, final double minPercentage) {
    final Map<String, String> filters = new LinkedHashMap<>();
    filters.put("desde", since.toString());
    filters.put("porcentaje_minimo", String.valueOf(minPercentage));
    return run(
        "aumentos_salariales",
        "Empleados con aumentos salariales",
        filters,
        SQL_SALARY_INCREASES,
        statement -> {
          statement.setDate(1, Date.valueOf(since));
          statement.setDouble(2, minPercentage);
        });
  }

  // ------------------------------------------------------------------ helpers

  @FunctionalInterface
  private interface ParameterBinder {
    void bind(PreparedStatement statement) throws SQLException;
  }

  private ReportResult run(
      final String queryId,
      final String title,
      final Map<String, String> filters,
      final String sql,
      final ParameterBinder binder) {
    try (final PreparedStatement statement = connection.prepareStatement(sql)) {
      binder.bind(statement);
      try (final ResultSet resultSet = statement.executeQuery()) {
        return toReport(queryId, title, filters, resultSet);
      }
    } catch (final SQLException exception) {
      throw PayrollQueryException.becauseQueryFailed(title, exception);
    }
  }

  private static ReportResult toReport(
      final String queryId,
      final String title,
      final Map<String, String> filters,
      final ResultSet resultSet)
      throws SQLException {
    final ResultSetMetaData meta = resultSet.getMetaData();
    final int columnCount = meta.getColumnCount();
    final List<String> columns = new ArrayList<>();
    for (int i = 1; i <= columnCount; i++) {
      columns.add(meta.getColumnLabel(i));
    }
    final List<List<Object>> rows = new ArrayList<>();
    while (resultSet.next()) {
      final List<Object> row = new ArrayList<>(columnCount);
      for (int i = 1; i <= columnCount; i++) {
        row.add(normalize(resultSet.getObject(i)));
      }
      rows.add(row);
    }
    return new ReportResult(queryId, title, filters, columns, rows, LocalDateTime.now());
  }

  /** Deja solo String, Number o null para que cualquier exportador pueda escribir el valor. */
  private static Object normalize(final Object value) {
    if (value == null || value instanceof Number) {
      return value;
    }
    if (value instanceof Date date) {
      return date.toLocalDate().toString();
    }
    if (value instanceof Timestamp timestamp) {
      return timestamp.toLocalDateTime().toString();
    }
    return value.toString();
  }
}
