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

/**
 * HR report of total gross pay for a month, grouped by job title or by division.
 * One class serves both variants; the byTitle flag chooses the grouping.
 */
public final class MonthlyPayReport extends AbstractReportDefinition {
    // true = group by job title, false = group by division
    private final boolean byTitle;
    // Month input field and its panel
    private final JTextField month = new JTextField(16);
    private final JPanel panel;

    /**
     * Creates the report.
     *
     * @param navigator the window controller
     * @param session the signed-in user
     * @param repository where the report data comes from
     * @param byTitle true to group by job title, false to group by division
     */
    public MonthlyPayReport(
            ScreenNavigator navigator,
            AccountSession session,
            ReportRepository repository,
            boolean byTitle) {
        super(navigator, session, repository);
        this.byTitle = byTitle;
        panel = new JPanel(new GridLayout(0, 1, 0, 6));
        panel.setBackground(UiTheme.WHITE);
        // Default to the current month
        month.setText(YearMonth.now().toString());
        UiTheme.addField(panel, "Month (YYYY-MM, e.g. 2026-01)", month);
    }

    @Override
    /**
     * Returns the report name, which depends on the grouping.
     *
     * @return the label
     */
    public String label() {
        return byTitle ? "Monthly gross pay by job title" : "Monthly gross pay by division";
    }

    @Override
    /**
     * Returns the month input panel.
     *
     * @return the parameter panel
     */
    public JPanel parameterPanel() {
        return panel;
    }

    @Override
    /**
     * Validates the month and loads the totals in the background.
     *
     * @param trigger the Run button
     * @param backButton the Back button
     */
    public void run(JButton trigger, JButton backButton) {
        YearMonth period;
        // Month must be in YYYY-MM format
        try {
            period = YearMonth.parse(month.getText().strip());
        } catch (DateTimeParseException e) {
            navigator.showError("Enter a valid month in YYYY-MM format.");
            return;
        }

        navigator.runRequest(
                // Choose the repository method that matches the grouping
                trigger,
                () -> byTitle
                        ? repository.monthlyPayByTitle(period)
                        : repository.monthlyPayByDivision(period),
                this::showResults,
                "The database could not load the report.",
                backButton);
    }

    /**
     * Shows the totals in a dialog with a group filter.
     *
     * @param totals one total per job title or division
     */
    private void showResults(List<PayTotal> totals) {
        if (totals.isEmpty()) {
            navigator.showInfo("No matching records were found.");
            return;
        }

        // Wording depends on the grouping
        String columnHeader = byTitle ? "Job title" : "Division";
        String allLabel = byTitle ? "All job titles" : "All divisions";
        String filterLabel = byTitle ? "Filter by job title" : "Filter by division";

        // Distinct group names for the filter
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