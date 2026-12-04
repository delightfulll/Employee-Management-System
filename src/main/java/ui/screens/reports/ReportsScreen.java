package ui.screens.reports;

import auth.AccountSession;
import auth.AccountSession.Role;
import reports.MySqlReportRepository;
import reports.ReportRepository;
import ui.common.AbstractFormScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;
import ui.screens.session.SessionDashboardScreen;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.concurrent.Callable;

public final class ReportsScreen extends AbstractFormScreen {
    private final AccountSession session;

    private JComboBox<String> report;
    private JTextField start;
    private JTextField end;
    private JTextField month;
    private JButton run;
    private JButton back;

    public ReportsScreen(ScreenNavigator navigator, AccountSession session) {
        super(navigator);
        this.session = session;
    }

    @Override
    public String title() {
        return "Reports";
    }

    @Override
    protected JPanel buildFormBody() {
        boolean hr = session.role() == Role.HR_ADMIN;

        report = UiTheme.createComboBox();
        report.addItem("New hires");

        if (hr) {
            report.addItem("Monthly gross pay by job title");
            report.addItem("Monthly gross pay by division");
            report.addItem("Employees grouped by job title");
        } else {
            report.addItem("My pay statement history");
        }

        start = new JTextField(16);
        end = new JTextField(16);
        month = new JTextField(16);

        JPanel rangeFields = new JPanel(new GridLayout(0, 1, 0, 6));
        UiTheme.addField(rangeFields, "Start date (YYYY-MM-DD)", start);
        UiTheme.addField(rangeFields, "End date (YYYY-MM-DD)", end);

        JPanel monthFields = new JPanel(new GridLayout(0, 1, 0, 6));
        UiTheme.addField(monthFields, "Month (YYYY-MM)", month);
        monthFields.setVisible(false);

        JPanel dates = new JPanel(new BorderLayout());
        dates.add(rangeFields, BorderLayout.NORTH);
        dates.add(monthFields, BorderLayout.SOUTH);

        report.addActionListener(event -> {
            int index = report.getSelectedIndex();
            rangeFields.setVisible(index == 0);
            monthFields.setVisible(hr && (index == 1 || index == 2));
            navigator.packWindow();
        });

        JPanel fields = new JPanel(new BorderLayout(0, 6));
        fields.add(report, BorderLayout.NORTH);
        fields.add(dates, BorderLayout.CENTER);
        return fields;
    }

    @Override
    protected JPanel buildActionBar() {
        run = UiTheme.createButton("Run report");
        back = UiTheme.smallNavigationButton(
                "Back",
                "←",
                () -> navigator.showScreen(new SessionDashboardScreen(navigator, session)));

        run.addActionListener(event -> submit());
        return UiTheme.actions(run, back);
    }

    private void submit() {
        ReportRepository reports = new MySqlReportRepository();
        boolean hr = session.role() == Role.HR_ADMIN;
        int index = report.getSelectedIndex();
        String reportTitle = (String) report.getSelectedItem();

        Callable<String> request;
        try {
            if (index == 0) {
                LocalDate from = LocalDate.parse(start.getText().strip());
                LocalDate to = LocalDate.parse(end.getText().strip());
                if (to.isBefore(from)) {
                    showError("The end date must be on or after the start date.");
                    return;
                }
                request = () -> reportText(
                        "Hire date | Employee",
                        reports.newHires(from, to).stream()
                                .map(row -> row.hireDate() + " | "
                                        + row.firstName() + " " + row.lastName())
                                .toList());
            } else if (!hr) {
                request = () -> reportText(
                        "Pay date | Gross pay | Federal tax | Medicare | Social Security | State tax | 401(k) | Health care",
                        reports.payHistory(session.employeeId()).stream()
                                .map(row -> "%s | %s | %s | %s | %s | %s | %s | %s".formatted(
                                        row.date(),
                                        row.earnings(),
                                        row.federalTax(),
                                        row.medicare(),
                                        row.socialSecurity(),
                                        row.stateTax(),
                                        row.retirement(),
                                        row.healthCare()))
                                .toList());
            } else if (index == 3) {
                request = () -> reportText(
                        "Job title | Employee | ID",
                        reports.employeesByTitle().stream()
                                .map(row -> "%s | %s %s | %d".formatted(
                                        row.title(),
                                        row.firstName(),
                                        row.lastName(),
                                        row.employeeId()))
                                .toList());
            } else {
                YearMonth period = YearMonth.parse(month.getText().strip());
                request = () -> {
                    var totals = index == 1
                            ? reports.monthlyPayByTitle(period)
                            : reports.monthlyPayByDivision(period);
                    return reportText(
                            index == 1 ? "Job title | Gross pay" : "Division | Gross pay",
                            totals.stream()
                                    .map(row -> row.group() + " | " + row.grossPay())
                                    .toList());
                };
            }
        } catch (DateTimeParseException e) {
            showError("Enter a valid date in the requested format.");
            return;
        }

        runRequest(
                run,
                request,
                result -> {
                    JTextArea output = new JTextArea(result, 16, 72);
                    output.setEditable(false);
                    output.setCaretPosition(0);

                    JOptionPane.showMessageDialog(
                            navigator.parentFrame(),
                            new JScrollPane(output),
                            reportTitle,
                            JOptionPane.PLAIN_MESSAGE);
                },
                "The database could not load the report.",
                back);
    }

    private static String reportText(String header, List<String> rows) {
        return rows.isEmpty() ? "No matching records." : header + "\n" + String.join("\n", rows);
    }

    @Override
    public JButton defaultButton() {
        return run;
    }
}
