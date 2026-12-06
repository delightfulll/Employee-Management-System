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

/**
 * HR report listing employees grouped under their job title, with a job-title filter.
 * The job titles for the filter are loaded in the background when the report is created.
 */
public final class GroupedEmployeesReport extends AbstractReportDefinition {
    // Text of the "no filter" entry
    private static final String ALL_TITLES = "All job titles";

    // Filter drop-down and the panel that contains it
    private final JComboBox<String> titleFilter;
    private final JPanel panel;

    /**
     * Creates the report and starts loading the job titles for the filter.
     *
     * @param navigator the window controller
     * @param session the signed-in user
     * @param repository where the report data comes from
     */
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

        // Load the job titles in the background so creating the report does not block the screen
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
                    // If loading fails the filter simply keeps the "All job titles" entry
                }
            }
        }.execute();
    }

    @Override
    /**
     * Returns the report name.
     *
     * @return the label
     */
    public String label() {
        return "Employees grouped by job title";
    }

    @Override
    /**
     * Returns the filter panel.
     *
     * @return the parameter panel
     */
    public JPanel parameterPanel() {
        return panel;
    }

    @Override
    /**
     * Loads every employee with their job title and shows the report.
     *
     * @param trigger the Run button
     * @param backButton the Back button
     */
    public void run(JButton trigger, JButton backButton) {
        // Remember the title the user selected before running
        String initialSelection = (String) titleFilter.getSelectedItem();
        navigator.runRequest(
                trigger,
                repository::employeesByTitle,
                members -> showResults(members, initialSelection),
                "The database could not load the report.",
                backButton);
    }

    /**
     * Opens the result dialog.
     *
     * @param members all employees with their job titles
     * @param initialSelection the filter value to start with
     */
    private void showResults(List<TitleMember> members, String initialSelection) {
        if (members.isEmpty()) {
            navigator.showInfo("No matching records were found.");
            return;
        }

        // Distinct job titles for the dialog's own filter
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

    /**
     * Builds the HTML for the chosen job title (or all titles).
     *
     * @param members all employees
     * @param selectedTitle the job title to show, or "All job titles"
     * @return the HTML, or null if nobody matches
     */
    private static String groupedEmployeesHtml(List<TitleMember> members, String selectedTitle) {
        // Group by title, keeping only the selected one when a filter is active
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

        // One heading per title with the count, then one row per employee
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
