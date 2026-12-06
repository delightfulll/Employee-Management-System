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
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Screen where the user picks a report, enters its parameters and runs it.
 *
 * The screen knows nothing about individual reports: it builds a list of ReportDefinition
 * objects (HR administrators get more reports than employees) and delegates to them.
 * A CardLayout shows the parameter panel of the selected report.
 */
public final class ReportsScreen extends AbstractFormScreen {
    // The signed-in user (decides which reports are offered)
    private final AccountSession session;
    // Reports available to this user
    private final List<ReportDefinition> definitions = new ArrayList<>();

    // Report drop-down and buttons
    private JComboBox<String> reportSelector;
    private JButton run;
    private JButton back;

    /**
     * Creates the screen.
     *
     * @param navigator the window controller
     * @param session the signed-in user
     */
    public ReportsScreen(ScreenNavigator navigator, AccountSession session) {
        super(navigator);
        this.session = session;
    }

    @Override
    /**
     * Returns the heading.
     *
     * @return the title
     */
    public String title() {
        return "Reports";
    }

    @Override
    /**
     * Builds the report selector and the parameter area.
     *
     * @return the form body
     */
    protected JPanel buildFormBody() {
        // Repository interface: reports depend on the abstraction, MySQL is only chosen here
        ReportRepository repository = new MySqlReportRepository();
        definitions.clear();
        // Every user may run the New hires report
        definitions.add(new NewHiresReport(navigator, session, repository));

        // HR administrators get management reports; employees get their own pay history
        if (session.role() == Role.HR_ADMIN) {
            definitions.add(new MonthlyPayReport(navigator, session, repository, true));
            definitions.add(new MonthlyPayReport(navigator, session, repository, false));
            definitions.add(new GroupedEmployeesReport(navigator, session, repository));
        } else {
            definitions.add(new PayHistoryReport(navigator, session, repository));
        }

        // CardLayout shows only the parameter panel of the selected report
        reportSelector = UiTheme.createComboBox();
        CardLayout parameterLayout = new CardLayout();
        JPanel parameterCards = new JPanel(parameterLayout);
        parameterCards.setBackground(UiTheme.WHITE);

        // Fill the drop-down and add each report's parameter panel as a card
        for (int i = 0; i < definitions.size(); i++) {
            ReportDefinition definition = definitions.get(i);
            reportSelector.addItem(definition.label());
            parameterCards.add(definition.parameterPanel(), String.valueOf(i));
        }

        // Switch card when another report is selected, and resize the window to fit
        reportSelector.addActionListener(event -> {
            int index = reportSelector.getSelectedIndex();
            if (index >= 0) {
                parameterLayout.show(parameterCards, String.valueOf(index));
                navigator.packWindow();
            }
        });

        JPanel fields = new JPanel(new BorderLayout(0, 8));
        fields.setBackground(UiTheme.WHITE);
        fields.add(reportSelector, BorderLayout.NORTH);
        fields.add(parameterCards, BorderLayout.CENTER);
        return fields;
    }

    @Override
    protected JPanel buildActionBar() {
        /**
         * Builds the Run and Back buttons.
         *
         * @return the action bar
         */
        run = UiTheme.createButton("Run report");
        back = UiTheme.smallNavigationButton(
                "Back",
                "←",
                () -> navigator.showScreen(new SessionDashboardScreen(navigator, session)));

        // Run the selected report
        run.addActionListener(event -> {
            int index = reportSelector.getSelectedIndex();
            if (index >= 0 && index < definitions.size()) {
                definitions.get(index).run(run, back);
            }
        });

        return UiTheme.actions(run, back);
    }

    @Override
    /**
     * Returns the default (Enter) button.
     *
     * @return the run button
     */
    public JButton defaultButton() {
        return run;
    }
}
