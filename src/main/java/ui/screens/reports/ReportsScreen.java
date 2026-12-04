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

public final class ReportsScreen extends AbstractFormScreen {
    private final AccountSession session;
    private final List<ReportDefinition> definitions = new ArrayList<>();

    private JComboBox<String> reportSelector;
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
        ReportRepository repository = new MySqlReportRepository();
        definitions.clear();
        definitions.add(new NewHiresReport(navigator, session, repository));

        if (session.role() == Role.HR_ADMIN) {
            definitions.add(new MonthlyPayReport(navigator, session, repository, true));
            definitions.add(new MonthlyPayReport(navigator, session, repository, false));
            definitions.add(new GroupedEmployeesReport(navigator, session, repository));
        } else {
            definitions.add(new PayHistoryReport(navigator, session, repository));
        }

        reportSelector = UiTheme.createComboBox();
        CardLayout parameterLayout = new CardLayout();
        JPanel parameterCards = new JPanel(parameterLayout);
        parameterCards.setBackground(UiTheme.WHITE);

        for (int i = 0; i < definitions.size(); i++) {
            ReportDefinition definition = definitions.get(i);
            reportSelector.addItem(definition.label());
            parameterCards.add(definition.parameterPanel(), String.valueOf(i));
        }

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
        run = UiTheme.createButton("Run report");
        back = UiTheme.smallNavigationButton(
                "Back",
                "←",
                () -> navigator.showScreen(new SessionDashboardScreen(navigator, session)));

        run.addActionListener(event -> {
            int index = reportSelector.getSelectedIndex();
            if (index >= 0 && index < definitions.size()) {
                definitions.get(index).run(run, back);
            }
        });

        return UiTheme.actions(run, back);
    }

    @Override
    public JButton defaultButton() {
        return run;
    }
}
