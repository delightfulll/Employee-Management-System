package ui.screens.reports;

import auth.AccountSession;
import reports.ReportRepository;
import ui.common.ScreenNavigator;
import ui.common.Tables;
import ui.common.UiTheme;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Report of employees hired within a date range, shown as a table. Available to every role.
 */
public final class NewHiresReport extends AbstractReportDefinition {
    // Date range input fields and their panel
    private final JTextField start = new JTextField(16);
    private final JTextField end = new JTextField(16);
    private final JPanel panel;

    /**
     * Creates the report.
     *
     * @param navigator the window controller
     * @param session the signed-in user
     * @param repository where the report data comes from
     */
    public NewHiresReport(
            ScreenNavigator navigator,
            AccountSession session,
            ReportRepository repository) {
        super(navigator, session, repository);
        panel = new JPanel(new GridLayout(0, 1, 0, 6));
        panel.setBackground(UiTheme.WHITE);
        // Default range: from January 1 of this year until today
        start.setText(LocalDate.now().withDayOfYear(1).toString());
        end.setText(LocalDate.now().toString());
        UiTheme.addField(panel, "Start date (YYYY-MM-DD, e.g. 2026-01-31)", start);
        UiTheme.addField(panel, "End date (YYYY-MM-DD, e.g. 2026-12-31)", end);
    }

    /**
     * Shows the new hires in a table dialog.
     *
     * @param rows the table rows (name, job title, division, hire date)
     */
    private void showHires(Object[][] rows) {
        if (rows.length == 0) {
            navigator.showInfo("No matching records were found.");
            return;
        }
        showCloseDialog(Tables.create(
                new String[] { "Name", "Job title", "Division", "Hire date" }, rows, 760, 360));
    }

    @Override
    /**
     * Returns the report name.
     *
     * @return the label
     */
    public String label() {
        return "New hires";
    }

    @Override
    /**
     * Returns the date range input panel.
     *
     * @return the parameter panel
     */
    public JPanel parameterPanel() {
        return panel;
    }

    @Override
    /**
     * Validates the dates and loads the new hires in the background.
     *
     * @param trigger the Run button
     * @param backButton the Back button
     */
    public void run(JButton trigger, JButton backButton) {
        LocalDate from;
        LocalDate to;
        // Both dates must be valid YYYY-MM-DD values
        try {
            from = LocalDate.parse(start.getText().strip());
            to = LocalDate.parse(end.getText().strip());
        } catch (DateTimeParseException e) {
            navigator.showError("Enter a valid date in YYYY-MM-DD format.");
            return;
        }

        // The range must not be reversed
        if (to.isBefore(from)) {
            navigator.showError("The end date must be on or after the start date.");
            return;
        }

        // Convert the records into table rows in the background thread
        navigator.runRequest(
                trigger,
                () -> repository.newHires(from, to).stream()
                        .map(row -> new Object[] {
                                row.firstName() + " " + row.lastName(),
                                row.jobTitle(),
                                row.division(),
                                String.valueOf(row.hireDate())
                        })
                        .toArray(Object[][]::new),
                this::showHires,
                "The database could not load the report.",
                backButton);
    }
}