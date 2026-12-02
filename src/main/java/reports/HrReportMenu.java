package reports;

import java.io.PrintStream;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.List;
import java.util.Objects;
import java.util.Scanner;

public final class HrReportMenu extends ReportMenu {
    // The login workflow opens this menu after verifying HR access.
    public HrReportMenu(ReportRepository reports, Scanner input, PrintStream output) {
        super(reports, input, output);
    }

    @Override
    protected void showOptions() {
        super.showOptions();
        output.println("2. Monthly gross pay by job title");
        output.println("3. Monthly gross pay by division");
        output.println("4. Employees grouped by job title");
    }

    @Override
    protected void showReport(String choice) throws SQLException {
        switch (choice) {
            case "2" -> showPayTotals("Job title", reports.monthlyPayByTitle(readMonth()));
            case "3" -> showPayTotals("Division", reports.monthlyPayByDivision(readMonth()));
            case "4" -> showEmployeesByTitle();
            default -> output.println("Choose a report from the menu.");
        }
    }

    private YearMonth readMonth() {
        return YearMonth.parse(prompt("Month (YYYY-MM)"));
    }

    private void showPayTotals(String groupLabel, List<ReportRepository.PayTotal> totals) {
        showEmptyMessage(totals);
        if (!totals.isEmpty()) {
            output.println(groupLabel + " | Gross pay");
        }
        for (var total : totals) {
            output.printf("%s | %s%n", total.group(), total.grossPay());
        }
    }

    private void showEmployeesByTitle() throws SQLException {
        var members = reports.employeesByTitle();
        showEmptyMessage(members);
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
