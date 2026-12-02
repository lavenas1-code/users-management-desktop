package com.jcaa.usersmanagement.infrastructure.adapter.persistence.exception;

public final class PayrollQueryException extends RuntimeException {

  private PayrollQueryException(final String message, final Throwable cause) {
    super(message, cause);
  }

  public static PayrollQueryException becauseQueryFailed(
      final String queryName, final Throwable cause) {
    return new PayrollQueryException(
        String.format("No se pudo ejecutar la consulta '%s'.", queryName), cause);
  }
}
