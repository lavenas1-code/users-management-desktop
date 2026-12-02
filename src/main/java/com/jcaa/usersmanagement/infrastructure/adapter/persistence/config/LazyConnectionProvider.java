package com.jcaa.usersmanagement.infrastructure.adapter.persistence.config;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Entrega un {@link Connection} que se abre solo cuando se usa por primera vez y se reabre si se
 * cierra o deja de ser válida (p. ej. una base remota que estuvo inactiva). Así la aplicación
 * arranca aunque la base remota no responda: el fallo aparece al ejecutar la operación y el usuario
 * puede volver al menú.
 */
public final class LazyConnectionProvider implements InvocationHandler {

  private static final int VALIDATION_TIMEOUT_SECONDS = 3;

  private final DatabaseConfig config;
  private Connection delegate;

  private LazyConnectionProvider(final DatabaseConfig config) {
    this.config = config;
  }

  public static Connection create(final DatabaseConfig config) {
    return (Connection)
        Proxy.newProxyInstance(
            Connection.class.getClassLoader(),
            new Class<?>[] {Connection.class},
            new LazyConnectionProvider(config));
  }

  @Override
  public synchronized Object invoke(final Object proxy, final Method method, final Object[] args)
      throws Throwable {
    if ("close".equals(method.getName()) && delegate == null) {
      return null;
    }
    if ("toString".equals(method.getName())) {
      return "LazyConnection[" + config.host() + ":" + config.port() + "]";
    }
    try {
      return method.invoke(ensureConnection(), args);
    } catch (final InvocationTargetException exception) {
      throw exception.getCause();
    }
  }

  private Connection ensureConnection() throws SQLException {
    if (delegate == null || delegate.isClosed() || !delegate.isValid(VALIDATION_TIMEOUT_SECONDS)) {
      delegate = DatabaseConnectionFactory.createConnection(config);
    }
    return delegate;
  }
}
