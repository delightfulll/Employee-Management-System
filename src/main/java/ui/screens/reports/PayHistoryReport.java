package ui.screens.reports;

import auth.AccountSession;
import reports.ReportRepository;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;

import javax.swing.JButton;
import javax.swing.JPanel;

public final class PayHistoryReport extends AbstractReportDefinition {
    private final JPanel emptyPanel;

    public PayHistoryReport(
            ScreenNavigator navigator,
            AccountSession session,
            ReportRepository repository) {
        super(navigator, session, repository);
        emptyPanel = new JPanel();
        emptyPanel.setBackground(UiTheme.WHITE);
    }

    @Override
    public String label() {
        return "My pay statement history";
    }

    @Override
    public JPanel parameterPanel() {
        return emptyPanel;
    }

    @Override
    public void run(JButton trigger, JButton backButton) {
        navigator.runRequest(
                trigger,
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
