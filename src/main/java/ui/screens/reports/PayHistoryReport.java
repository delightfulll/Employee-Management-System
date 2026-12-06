package ui.screens.reports;

import auth.AccountSession;
import reports.ReportRepository;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;

import javax.swing.JButton;
import javax.swing.JPanel;

/**
 * Report for employees to see their own pay statement history. The employee ID comes
 * from the signed-in session, never from user input, so nobody can request another
 * person's pay.
 */
public final class PayHistoryReport extends AbstractReportDefinition {
    // Report with no input fields shows an empty panel
    private final JPanel emptyPanel;

    /**
     * Creates the report.
     *
     * @param navigator the window controller
     * @param session the signed-in user
     * @param repository where the report data comes from
     */
    public PayHistoryReport(
            ScreenNavigator navigator,
            AccountSession session,
            ReportRepository repository) {
        super(navigator, session, repository);
        emptyPanel = new JPanel();
        emptyPanel.setBackground(UiTheme.WHITE);
    }

    @Override
    /**
     * Returns the report name.
     *
     * @return the label
     */
    public String label() {
        return "My pay statement history";
    }

    @Override
    /**
     * Returns an empty panel, because this report needs no input.
     *
     * @return the empty panel
     */
    public JPanel parameterPanel() {
        return emptyPanel;
    }

    @Override
    /**
     * Loads the signed-in employee's pay statements and shows them as an HTML table.
     *
     * @param trigger the Run button
     * @param backButton the Back button
     */
    public void run(JButton trigger, JButton backButton) {
        navigator.runRequest(
                trigger,
                // Everything inside the lambda, including the HTML creation, runs in the background thread
                () -> reportHtml(
                        new String[] {
                                "Pay date", "Gross pay", "Federal tax", "Medicare",
                                "Social Security", "State tax", "401(k)", "Health care"
                        },
                        repository.payHistory(session.employeeId()).stream()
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
                                .toList()),
                this::showHtmlDialog,
                "The database could not load the report.",
                backButton);
    }
}
