package reports;

import java.io.PrintStream;
import java.sql.SQLException;
import java.util.Scanner;

/**
 * Console report menu for ordinary employees.
 * Adds a single report on top of the shared ones: the employee's own pay
 * statement history. The employee ID is fixed when the menu is created, so an
 * employee can only ever see their own data.
 */
public final class EmployeeReportMenu extends ReportMenu {
    // ID of the signed-in employee; used to restrict every query to that person
    private final int employeeId;

    /**
     * Creates the menu for one employee.
     *
     * @param reports where report data is read from
     * @param input source of typed choices
     * @param output where results are printed
     * @param employeeId the signed-in employee's ID
     */
    // The login workflow supplies the authenticated employee's ID.
    public EmployeeReportMenu(ReportRepository reports, Scanner input, PrintStream output, int employeeId) {
        super(reports, input, output);
        this.employeeId = employeeId;
    }

    // Adds the employee-only option after the shared "New hires" option
    @Override
    protected void showOptions() {
        super.showOptions();
        output.println("2. My pay statement history");
    }

    // Option 2 is the only extra report an employee has
    @Override
    protected void showReport(String choice) throws SQLException {
        // Anything other than option 2 is not valid for this role
        if (!choice.equals("2")) {
            output.println("Choose a report from the menu.");
            return;
        }
        // Only this employee's statements are loaded
        var statements = reports.payHistory(employeeId);
        showEmptyMessage(statements);
        if (!statements.isEmpty()) {
            // Column headings are shown only when there is data
            output.println("Pay date | Gross pay | Federal tax | Medicare | Social Security | State tax | 401(k) | Health care");
        }
        // One line per pay statement
        for (var statement : statements) {
            output.printf("%s | %s | %s | %s | %s | %s | %s | %s%n",
                    statement.date(), statement.earnings(), statement.federalTax(), statement.medicare(),
                    statement.socialSecurity(), statement.stateTax(), statement.retirement(), statement.healthCare());
        }
    }
}
