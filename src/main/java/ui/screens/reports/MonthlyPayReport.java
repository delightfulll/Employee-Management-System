package ui.screens.reports;

import auth.AccountSession;
import reports.ReportRepository;
import reports.ReportRepository.PayTotal;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.GridLayout;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class MonthlyPayReport extends AbstractReportDefinition {
    private final boolean byTitle;
    private final JTextField month = new JTextField(16);
    private final JPanel panel;

    public MonthlyPayReport(
            ScreenNavigator navigator,
            AccountSession session,
            ReportRepository repository,
            boolean byTitle) {
        super(navigator, session, repository);
        this.byTitle = byTitle;
        panel = new JPanel(new GridLayout(0, 1, 0, 6));
        panel.setBackground(UiTheme.WHITE);
        month.setText(YearMonth.now().toString());
        UiTheme.addField(panel, "Month (YYYY-MM, e.g. 2026-01)", month);
    }

    @Override
    public String label() {
        return byTitle ? "Monthly gross pay by job title" : "Monthly gross pay by division";
    }

    @Override
    public JPanel parameterPanel() {
        return panel;
    }

    @Override
    public void run(JButton trigger, JButton backButton) {
        YearMonth period;
        try {
            period = YearMonth.parse(month.getText().strip());
        } catch (DateTimeParseException e) {
            navigator.showError("Enter a valid month in YYYY-MM format.");
            return;
        }

        navigator.runRequest(
                trigger,
                () -> byTitle
                        ? repository.monthlyPayByTitle(period)
                        : repository.monthlyPayByDivision(period),
                this::showResults,
                "The database could not load the report.",
                backButton);
    }

    private void showResults(List<PayTotal> totals) {
        if (totals.isEmpty()) {
            navigator.showInfo("No matching records were found.");
            return;
        }

        String columnHeader = byTitle ? "Job title" : "Division";
        String allLabel = byTitle ? "All job titles" : "All divisions";
        String filterLabel = byTitle ? "Filter by job title" : "Filter by division";

        Set<String> distinctGroups = new LinkedHashSet<>();
        for (PayTotal row : totals) {
            distinctGroups.add(row.group());
        }

        showFilterableDialog(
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
}