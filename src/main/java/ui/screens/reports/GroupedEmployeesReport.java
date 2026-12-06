package ui.screens.reports;

import auth.AccountSession;
import dao.EmployeeDAO;
import reports.ReportRepository;
import reports.ReportRepository.TitleMember;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class GroupedEmployeesReport extends AbstractReportDefinition {
    private static final String ALL_TITLES = "All job titles";

    private final JComboBox<String> titleFilter;
    private final JPanel panel;

    public GroupedEmployeesReport(
            ScreenNavigator navigator,
            AccountSession session,
            ReportRepository repository) {
        super(navigator, session, repository);

        titleFilter = UiTheme.createComboBox();
        titleFilter.addItem(ALL_TITLES);
        titleFilter.setPreferredSize(new Dimension(260, 30));

        panel = new JPanel(new GridLayout(0, 1, 0, 6));
        panel.setBackground(UiTheme.WHITE);
        UiTheme.addField(panel, "Filter by job title", titleFilter);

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

    @Override
    public String label() {
        return "Employees grouped by job title";
    }

    @Override
    public JPanel parameterPanel() {
        return panel;
    }

    @Override
    public void run(JButton trigger, JButton backButton) {
        String initialSelection = (String) titleFilter.getSelectedItem();
        navigator.runRequest(
                trigger,
                repository::employeesByTitle,
                members -> showResults(members, initialSelection),
                "The database could not load the report.",
                backButton);
    }

    private void showResults(List<TitleMember> members, String initialSelection) {
        if (members.isEmpty()) {
            navigator.showInfo("No matching records were found.");
            return;
        }

        Set<String> distinctTitles = new LinkedHashSet<>();
        for (TitleMember member : members) {
            distinctTitles.add(member.title());
        }

        String initial = initialSelection == null ? ALL_TITLES : initialSelection;
        showFilterableDialog(
                "Filter by job title",
                ALL_TITLES,
                initial,
                distinctTitles,
                selected -> groupedEmployeesHtml(members, selected));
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

            html.append("<table cellspacing=\"0\" cellpadding=\"5\" style=\"width: 100%; border-collapse: collapse; margin-bottom: 8px;\">");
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
}
