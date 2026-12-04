package ui.screens.reports;

import auth.AccountSession;
import auth.AccountSession.Role;
import dao.EmployeeDAO;
import reports.MySqlReportRepository;
import reports.ReportRepository;
import reports.ReportRepository.PayTotal;
import reports.ReportRepository.TitleMember;
import ui.common.AbstractFormScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;
import ui.screens.session.SessionDashboardScreen;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;

public final class ReportsScreen extends AbstractFormScreen {
    private static final String ALL_TITLES = "All job titles";

    private final AccountSession session;

    private JComboBox<String> report;
    private JComboBox<String> titleFilter;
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

        titleFilter = UiTheme.createComboBox();
        titleFilter.addItem(ALL_TITLES);
        titleFilter.setPreferredSize(new Dimension(260, 30));

        JPanel titleFilterFields = new JPanel(new GridLayout(0, 1, 0, 6));
        UiTheme.addField(titleFilterFields, "Filter by job title", titleFilter);
        titleFilterFields.setVisible(false);

        if (hr) {
            new SwingWorker<Map<Integer, String>, Void>() {
                @Override
                protected Map<Integer, String> doInBackground() throws Exception {
                    return new EmployeeDAO().getJobTitles();
                }

                @Override
                protected void done() {
                    try {
                        get().values().forEach(titleFilter::addItem);
                    } catch (Exception ignored) {
                    }
                }
            }.execute();
        }

        JPanel dates = new JPanel(new BorderLayout());
        dates.add(rangeFields, BorderLayout.NORTH);
        dates.add(monthFields, BorderLayout.CENTER);
        dates.add(titleFilterFields, BorderLayout.SOUTH);

        report.addActionListener(event -> {
            int index = report.getSelectedIndex();
            rangeFields.setVisible(index == 0);
            monthFields.setVisible(hr && (index == 1 || index == 2));
            titleFilterFields.setVisible(hr && index == 3);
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
                request = () -> reportHtml(
                        new String[] { "Name", "Job title", "Division", "Hire date" },
                        reports.newHires(from, to).stream()
                                .map(row -> new String[] {
                                        row.firstName() + " " + row.lastName(),
                                        row.jobTitle(),
                                        row.division(),
                                        String.valueOf(row.hireDate())
                                })
                                .toList());
            } else if (!hr) {
                request = () -> reportHtml(
                        new String[] {
                                "Pay date", "Gross pay", "Federal tax", "Medicare",
                                "Social Security", "State tax", "401(k)", "Health care"
                        },
                        reports.payHistory(session.employeeId()).stream()
                                .map(row -> new String[] {
                                        String.valueOf(row.date()),
                                        String.valueOf(row.earnings()),
                                        String.valueOf(row.federalTax()),
                                        String.valueOf(row.medicare()),
                                        String.valueOf(row.socialSecurity()),
                                        String.valueOf(row.stateTax()),
                                        String.valueOf(row.retirement()),
                                        String.valueOf(row.healthCare())
                                })
                                .toList());
            } else if (index == 3) {
                String initialSelection = (String) titleFilter.getSelectedItem();
                runRequest(
                        run,
                        reports::employeesByTitle,
                        members -> showGroupedEmployeesDialog(members, initialSelection, reportTitle),
                        "The database could not load the report.",
                        back);
                return;
            } else {
                YearMonth period = YearMonth.parse(month.getText().strip());
                boolean byTitle = index == 1;
                runRequest(
                        run,
                        () -> byTitle
                                ? reports.monthlyPayByTitle(period)
                                : reports.monthlyPayByDivision(period),
                        totals -> showPayTotalsDialog(totals, byTitle, reportTitle),
                        "The database could not load the report.",
                        back);
                return;
            }
        } catch (DateTimeParseException e) {
            showError("Enter a valid date in the requested format.");
            return;
        }

        runRequest(
                run,
                request,
                result -> {
                    if (result == null) {
                        showInfo("No matching records were found.");
                        return;
                    }
                    JEditorPane output = new JEditorPane("text/html", result);
                    output.setEditable(false);
                    output.setBackground(UiTheme.WHITE);
                    output.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
                    output.setCaretPosition(0);

                    JScrollPane scroll = new JScrollPane(output);
                    scroll.setPreferredSize(new Dimension(760, 360));

                    JOptionPane.showMessageDialog(
                            navigator.parentFrame(),
                            scroll,
                            reportTitle,
                            JOptionPane.PLAIN_MESSAGE);
                },
                "The database could not load the report.",
                back);
    }

    private void showPayTotalsDialog(
            List<PayTotal> totals,
            boolean byTitle,
            String reportTitle) {
        if (totals.isEmpty()) {
            showInfo("No matching records were found.");
            return;
        }

        String columnHeader = byTitle ? "Job title" : "Division";
        String allLabel = byTitle ? ALL_TITLES : "All divisions";
        String filterLabel = byTitle ? "Filter by job title" : "Filter by division";

        Set<String> distinctGroups = new LinkedHashSet<>();
        for (PayTotal row : totals) {
            distinctGroups.add(row.group());
        }

        showFilterableReportDialog(
                reportTitle,
                filterLabel,
                allLabel,
                allLabel,
                distinctGroups,
                selected -> reportHtml(
                        new String[] { columnHeader, "Gross pay" },
                        totals.stream()
                                .filter(row -> allLabel.equals(selected) || row.group().equals(selected))
                                .map(row -> new String[] { row.group(), String.valueOf(row.grossPay()) })
                                .toList()));
    }

    private void showGroupedEmployeesDialog(
            List<TitleMember> members,
            String initialSelection,
            String reportTitle) {
        if (members.isEmpty()) {
            showInfo("No matching records were found.");
            return;
        }

        Set<String> distinctTitles = new LinkedHashSet<>();
        for (TitleMember member : members) {
            distinctTitles.add(member.title());
        }

        String initial = initialSelection == null ? ALL_TITLES : initialSelection;
        showFilterableReportDialog(
                reportTitle,
                "Filter by job title",
                ALL_TITLES,
                initial,
                distinctTitles,
                selected -> groupedEmployeesHtml(members, selected));
    }

    private void showFilterableReportDialog(
            String reportTitle,
            String filterLabel,
            String allOption,
            String initialSelection,
            Set<String> options,
            java.util.function.Function<String, String> htmlBuilder) {
        String initialHtml = htmlBuilder.apply(initialSelection);
        if (initialHtml == null) {
            showInfo("No matching records were found.");
            return;
        }

        JEditorPane output = new JEditorPane("text/html", initialHtml);
        output.setEditable(false);
        output.setBackground(UiTheme.WHITE);
        output.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        output.setCaretPosition(0);

        JScrollPane scroll = new JScrollPane(output);
        scroll.setPreferredSize(new Dimension(760, 360));

        JComboBox<String> dialogFilter = UiTheme.createComboBox();
        dialogFilter.addItem(allOption);
        options.forEach(dialogFilter::addItem);
        dialogFilter.setSelectedItem(initialSelection);
        dialogFilter.setPreferredSize(new Dimension(260, 30));

        dialogFilter.addActionListener(event -> {
            String chosen = (String) dialogFilter.getSelectedItem();
            String updated = htmlBuilder.apply(chosen);
            output.setText(updated == null ? "" : updated);
            output.setCaretPosition(0);
        });

        JPanel filterBar = new JPanel(new BorderLayout(10, 0));
        filterBar.setBackground(UiTheme.WHITE);
        filterBar.add(new JLabel(filterLabel), BorderLayout.WEST);
        filterBar.add(dialogFilter, BorderLayout.CENTER);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBackground(UiTheme.WHITE);
        content.add(filterBar, BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);

        JOptionPane.showMessageDialog(
                navigator.parentFrame(),
                content,
                reportTitle,
                JOptionPane.PLAIN_MESSAGE);
    }

    private static String groupedEmployeesHtml(List<TitleMember> members, String selectedTitle) {
        Map<String, List<TitleMember>> grouped = new LinkedHashMap<>();
        for (TitleMember member : members) {
            if (selectedTitle == null || ALL_TITLES.equals(selectedTitle)
                    || member.title().equals(selectedTitle)) {
                grouped.computeIfAbsent(member.title(), ignored -> new ArrayList<>()).add(member);
            }
        }
        if (grouped.isEmpty()) {
            return null;
        }

        StringBuilder html = new StringBuilder("""
                <html>
                <body style="font-family: 'Avenir Next', sans-serif; font-size: 13px; color: #233044; margin: 0;">
                """);

        for (Map.Entry<String, List<TitleMember>> entry : grouped.entrySet()) {
            html.append("<p style=\"margin: 12px 0 6px 0; font-size: 15px; font-weight: bold; color: #30486e; ")
                    .append("border-bottom: 1px solid #e1e6ed; padding-bottom: 4px;\">")
                    .append(escapeHtml(entry.getKey()))
                    .append(" (")
                    .append(entry.getValue().size())
                    .append(")</p>");

            html.append(
                    "<table cellspacing=\"0\" cellpadding=\"5\" style=\"width: 100%; border-collapse: collapse; margin-bottom: 8px;\">");
            for (TitleMember member : entry.getValue()) {
                html.append("<tr style=\"background-color: #f5f7fa;\">")
                        .append("<td style=\"border: 1px solid #e1e6ed;\">")
                        .append(escapeHtml(member.firstName() + " " + member.lastName()))
                        .append("  —  ID ")
                        .append(member.employeeId())
                        .append("</td></tr>");
            }
            html.append("</table>");
        }

        html.append("</body></html>");
        return html.toString();
    }

    private static String reportHtml(String[] headers, List<String[]> rows) {
        if (rows.isEmpty()) {
            return null;
        }

        StringBuilder html = new StringBuilder("""
                <html>
                <body style="font-family: 'Avenir Next', sans-serif; font-size: 13px; color: #233044; margin: 0;">
                <table cellspacing="0" cellpadding="6" style="width: 100%; border-collapse: collapse;">
                <tr style="background-color: #f5f7fa; border-bottom: 1px solid #e1e6ed;">
                """);

        for (String header : headers) {
            html.append(
                    "<th align=\"left\" style=\"color: #30486e; font-weight: bold; border-bottom: 2px solid #e1e6ed;\">")
                    .append(escapeHtml(header))
                    .append("</th>");
        }
        html.append("</tr>");

        for (int r = 0; r < rows.size(); r++) {
            String bg = (r % 2 == 1) ? "#fafbfd" : "#ffffff";
            html.append("<tr style=\"background-color: ").append(bg).append(";\">");
            for (String cell : rows.get(r)) {
                html.append("<td style=\"border-bottom: 1px solid #eef1f5;\">")
                        .append(escapeHtml(cell == null ? "" : cell))
                        .append("</td>");
            }
            html.append("</tr>");
        }

        html.append("</table></body></html>");
        return html.toString();
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    @Override
    public JButton defaultButton() {
        return run;
    }
}
