package ui;

import auth.AccountSession;
import reports.EmployeeReportMenu;
import reports.HrReportMenu;
import reports.ReportMenu;
import reports.ReportRepository;

import java.io.PrintStream;
import java.util.Scanner;

public final class SessionMenu {
    private final ReportRepository reports;
    private final Scanner input;
    private final PrintStream output;

    public SessionMenu(ReportRepository reports, Scanner input, PrintStream output) {
        this.reports = reports;
        this.input = input;
        this.output = output;
    }

    public void run(AccountSession session) {
        boolean isHrAdmin = session.role() == AccountSession.Role.HR_ADMIN;
        ReportMenu reportMenu = isHrAdmin
                ? new HrReportMenu(reports, input, output)
                : new EmployeeReportMenu(reports, input, output, session.employeeId());

        output.printf("Signed in as %s.%n", session.username());
        while (true) {
            output.println("1. Reports");
            if (isHrAdmin) {
                output.println("2. Add an employee");
            }
            output.println("0. Log out");
            output.print("Choose an option: ");
            output.flush();
            if (!input.hasNextLine()) {
                return;
            }
            String choice = input.nextLine().strip();
            if (choice.equals("0")) {
                output.println("Logged out.");
                return;
            }
            if (choice.equals("1")) {
                reportMenu.run();
            } else if (choice.equals("2") && isHrAdmin) {
                AddEmployeeForm.run(input);
            } else {
                output.println("Choose an option from the menu.");
            }
        }
    }
}
