package ui.screens.reports;

import auth.AccountSession;
import reports.ReportRepository;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public final class NewHiresReport extends AbstractReportDefinition {
    private final JTextField start = new JTextField(16);
    private final JTextField end = new JTextField(16);
    private final JPanel panel;

    public NewHiresReport(
            ScreenNavigator navigator,
            AccountSession session,
            ReportRepository repository) {
        super(navigator, session, repository);
        panel = new JPanel(new GridLayout(0, 1, 0, 6));
        panel.setBackground(UiTheme.WHITE);
        UiTheme.addField(panel, "Start date (YYYY-MM-DD)", start);
        UiTheme.addField(panel, "End date (YYYY-MM-DD)", end);
    }

    @Override
    public String label() {
        return "New hires";
    }

    @Override
    public JPanel parameterPanel() {
        return panel;
    }

    @Override
    public void run(JButton trigger, JButton backButton) {
        LocalDate from;
        LocalDate to;
        try {
            from = LocalDate.parse(start.getText().strip());
            to = LocalDate.parse(end.getText().strip());
        } catch (DateTimeParseException e) {
            navigator.showError("Enter a valid date in YYYY-MM-DD format.");
            return;
        }

        if (to.isBefore(from)) {
            navigator.showError("The end date must be on or after the start date.");
            return;
        }

        navigator.runRequest(
                trigger,
                () -> reportHtml(
                        new String[] { "Name", "Job title", "Division", "Hire date" },
                        repository.newHires(from, to).stream()
                                .map(row -> new String[] {
                                        row.firstName() + " " + row.lastName(),
                                        row.jobTitle(),
                                        row.division(),
                                        String.valueOf(row.hireDate())
                                })
                                .toList()),
                this::showHtmlDialog,
                "The database could not load the report.",
                backButton);
    }
}
