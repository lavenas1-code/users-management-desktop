package com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.cli.handler;

import com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.cli.PayrollReportsCli;

/** Abre el submenú de consultas y reportes desde el menú principal. */
public final class PayrollReportsHandler implements OperationHandler {

  private final PayrollReportsCli payrollReportsCli;

  public PayrollReportsHandler(final PayrollReportsCli payrollReportsCli) {
    this.payrollReportsCli = payrollReportsCli;
  }

  @Override
  public void handle() {
    payrollReportsCli.start();
  }
}
