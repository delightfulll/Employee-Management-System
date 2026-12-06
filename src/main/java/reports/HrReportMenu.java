package reports;

import java.io.PrintStream;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.List;
import java.util.Objects;
import java.util.Scanner;

/**
 * Console report menu for HR administrators.
 * Adds the management reports (monthly pay by job title and by division, and
 * employees grouped by job title) to the shared "New hires" report.
 */
public final class HrReportMenu extends ReportMenu {
    /**
     * Creates the HR menu.
     *
     * @param reports where report data is read from
     * @param input source of typed choices
     * @param output where results are printed
     */
    // The login workflow opens this menu after verifying HR access.
    public HrReportMenu(ReportRepository reports, Scanner input, PrintStream output) {
        super(reports, input, output);
    }

    // Adds the HR-only options after the shared "New hires" option
    @Override
    protected void showOptions() {
        super.showOptions();
        output.println("2. Monthly gross pay by job title");
        output.println("3. Monthly gross pay by division");
        output.println("4. Employees grouped by job title");
    }

    // Route each HR menu option to the matching report
    @Override
    protected void showReport(String choice) throws SQLException {
        switch (choice) {
            case "2" -> showPayTotals("Job title", reports.monthlyPayByTitle(readMonth()));
            case "3" -> showPayTotals("Division", reports.monthlyPayByDivision(readMonth()));
            case "4" -> showEmployeesByTitle();
            default -> output.println("Choose a report from the menu.");
        }
    }

    /**
     * Asks the user for a month.
     *
     * @return the parsed month
     * @throws java.time.format.DateTimeParseException if the text is not YYYY-MM
     */
    private YearMonth readMonth() {
        return YearMonth.parse(prompt("Month (YYYY-MM)"));
    }

    /**
     * Prints monthly pay totals in a two-column layout.
     *
     * @param groupLabel heading for the group column (for example "Job title")
     * @param totals the totals to print
     */
    private void showPayTotals(String groupLabel, List<ReportRepository.PayTotal> totals) {
        showEmptyMessage(totals);
        if (!totals.isEmpty()) {
            output.println(groupLabel + " | Gross pay");
        }
        for (var total : totals) {
            output.printf("%s | %s%n", total.group(), total.grossPay());
        }
    }

    /**
     * Prints every employee under the heading of their job title.
     *
     * @throws SQLException if the query fails
     */
    private void showEmployeesByTitle() throws SQLException {
        var members = reports.employeesByTitle();
        showEmptyMessage(members);
        // Rows are ordered by title, so print a new heading each time the title changes
        Integer previousTitle = null;
        boolean first = true;
        for (var member : members) {
            if (first || !Objects.equals(previousTitle, member.titleId())) {
                output.println(member.title());
                previousTitle = member.titleId();
                first = false;
            }
            output.printf("  %s %s (ID %d)%n", member.firstName(), member.lastName(), member.employeeId());
        }
    }
}
