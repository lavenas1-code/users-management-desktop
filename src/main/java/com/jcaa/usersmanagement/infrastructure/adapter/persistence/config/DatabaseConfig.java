package com.jcaa.usersmanagement.infrastructure.adapter.persistence.config;

public record DatabaseConfig(
    String host, int port, String databaseName, String username, String password, boolean useSsl) {

  private static final String URL_TEMPLATE =
      "jdbc:mysql://%s:%d/%s?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
  private static final String URL_TEMPLATE_SSL =
      "jdbc:mysql://%s:%d/%s?sslMode=REQUIRED&serverTimezone=UTC&connectTimeout=10000";

  /** Constructor de compatibilidad: conexión sin SSL (base local). */
  public DatabaseConfig(
      final String host,
      final int port,
      final String databaseName,
      final String username,
      final String password) {
    this(host, port, databaseName, username, password, false);
  }

  public String buildJdbcUrl() {
    return String.format(useSsl ? URL_TEMPLATE_SSL : URL_TEMPLATE, host, port, databaseName);
  }
}
