package reports;

import java.io.PrintStream;
import java.sql.SQLException;
import java.util.Scanner;

public final class EmployeeReportMenu extends ReportMenu {
    private final int employeeId;

    // The login workflow supplies the authenticated employee's ID.
    public EmployeeReportMenu(ReportRepository reports, Scanner input, PrintStream output, int employeeId) {
        super(reports, input, output);
        this.employeeId = employeeId;
    }

    @Override
    protected void showOptions() {
        super.showOptions();
        output.println("2. My pay statement history");
    }

    @Override
    protected void showReport(String choice) throws SQLException {
        if (!choice.equals("2")) {
            output.println("Choose a report from the menu.");
            return;
        }
        var statements = reports.payHistory(employeeId);
        showEmptyMessage(statements);
        if (!statements.isEmpty()) {
            output.println("Pay date | Gross pay | Federal tax | Medicare | Social Security | State tax | 401(k) | Health care");
        }
        for (var statement : statements) {
            output.printf("%s | %s | %s | %s | %s | %s | %s | %s%n",
                    statement.date(), statement.earnings(), statement.federalTax(), statement.medicare(),
                    statement.socialSecurity(), statement.stateTax(), statement.retirement(), statement.healthCare());
        }
    }
}
