package com.jcaa.usersmanagement.infrastructure.config;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mockStatic;

import com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.controller.UserController;
import java.sql.DriverManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/**
 * Tests for DependencyContainer.
 *
 * <p>La conexión a la base es perezosa: construir el contenedor NO abre ninguna conexión, de modo
 * que la aplicación arranca aunque la base remota no responda y el fallo se informa al ejecutar
 * una operación.
 */
@DisplayName("DependencyContainer")
class DependencyContainerTest {

  @Test
  @DisplayName("constructor wires all dependencies without opening a database connection")
  void shouldWireAllDependenciesWithoutConnecting() {
    try (final MockedStatic<DriverManager> mockedDriverManager = mockStatic(DriverManager.class)) {
      final DependencyContainer container = new DependencyContainer();

      assertNotNull(container.userController());
      assertNotNull(container.employeeController());
      assertNotNull(container.payrollReportController());
      mockedDriverManager.verifyNoInteractions();
    }
  }

  @Test
  @DisplayName("userController() returns the same instance on every call")
  void shouldReturnTheSameUserControllerInstanceOnEveryCall() {
    final DependencyContainer container = new DependencyContainer();

    final UserController first = container.userController();
    final UserController second = container.userController();

    assertSame(first, second);
  }
}
