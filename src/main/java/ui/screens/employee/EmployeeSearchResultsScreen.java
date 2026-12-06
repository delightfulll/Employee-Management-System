package ui.screens.employee;

import auth.AccountSession;
import dao.EmployeeDAO;
import dao.EmployeeDAO.EmployeeSearchResult;
import ui.common.AbstractFormScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.util.List;
import java.util.Map;

/**
 * Shows a scrollable list of employees that matched a search, one clickable row per
 * employee. Clicking a row opens that employee's details page, whose Back button
 * returns to this list.
 */
public final class EmployeeSearchResultsScreen extends AbstractFormScreen {
    // The signed-in user (passed on to the details page)
    private final AccountSession session;
    // Description of the search shown above the list
    private final String subtitle;
    // The matches to display
    private final List<EmployeeSearchResult> results;
    // The Back button
    private JButton back;

    /**
     * Creates the screen.
     *
     * @param navigator the window controller
     * @param session the signed-in user
     * @param subtitle text describing the search criteria
     * @param results the matching employees
     */
    public EmployeeSearchResultsScreen(
            ScreenNavigator navigator,
            AccountSession session,
            String subtitle,
            List<EmployeeSearchResult> results) {
        super(navigator);
        this.session = session;
        this.subtitle = subtitle;
        this.results = results;
    }

    /**
     * Returns a heading that includes the number of matches.
     *
     * @return the title
     */
    @Override
    public String title() {
        return "Matching employees (" + results.size() + ")";
    }

    /**
     * Builds the scrollable list of results.
     *
     * @return the form body
     */
    @Override
    protected JPanel buildFormBody() {
        JPanel list = new JPanel();
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setBackground(UiTheme.WHITE);
        list.setBorder(BorderFactory.createEmptyBorder(4, 4, 8, 8));

        // Show what was searched for
        if (subtitle != null && !subtitle.isBlank()) {
            JLabel info = new JLabel(subtitle);
            info.setFont(UiTheme.BOLD_FONT);
            info.setForeground(UiTheme.ACCENT);
            info.setAlignmentX(Component.LEFT_ALIGNMENT);
            info.setBorder(BorderFactory.createEmptyBorder(4, 2, 10, 2));
            list.add(info);
        }

        // One button per employee
        for (EmployeeSearchResult result : results) {
            JButton rowButton = createRowButton(result);
            list.add(rowButton);
            list.add(Box.createVerticalStrut(6));
        }

        // Scroll bar for long lists
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(560, 340));
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(UiTheme.WHITE);
        wrapper.add(scroll, BorderLayout.CENTER);
        return wrapper;
    }

    /**
     * Creates one clickable row for an employee.
     *
     * @param result the employee and job title to show
     * @return the row button
     */
    private JButton createRowButton(EmployeeSearchResult result) {
        // Row text: name, ID and job title
        var emp = result.employee();
        String label = emp.getFname() + " " + emp.getLname()
                + "  —  ID " + emp.getEmpID()
                + "  —  " + result.jobTitle();

        JButton button = new JButton(label);
        button.setFont(UiTheme.REGULAR_FONT);
        button.setForeground(UiTheme.FOREGROUND);
        button.setBackground(UiTheme.BACKGROUND);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(9, 12, 9, 12)));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        // Hover highlight
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                button.setBackground(new Color(232, 237, 245));
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                button.setBackground(UiTheme.BACKGROUND);
            }
        });

        // Clicking loads the full record and opens it
        button.addActionListener(event -> openProfile(emp.getEmpID(), button));
        return button;
    }

    /**
     * Loads the full employee record and opens the details screen.
     *
     * @param employeeId the ID of the clicked employee
     * @param trigger the clicked row button
     */
    private void openProfile(int employeeId, JButton trigger) {
        runRequest(
                trigger,
                () -> new EmployeeDAO().getEmployeeForEdit(employeeId),
                loaded -> {
                    if (loaded == null) {
                        showError("The employee record could not be found.");
                    } else {
                        // Back on the details page returns to this same results list (this instance is reused)
                        navigator.showScreen(new EmployeeDetailsScreen(
                                navigator,
                                loaded,
                                false,
                                Map.of(),
                                session,
                                () -> navigator.showScreen(this)));
                    }
                },
                "The employee information could not be loaded.",
                back);
    }

    /**
     * Builds the Back button.
     *
     * @return the action bar
     */
    @Override
    protected JPanel buildActionBar() {
        back = UiTheme.smallNavigationButton(
                "Back",
                "←",
                () -> navigator.showScreen(new EmployeeSearchScreen(navigator, session)));
        return UiTheme.actions(back);
    }

    /**
     * Returns the default (Enter) button.
     *
     * @return the back button
     */
    @Override
    public JButton defaultButton() {
        return back;
    }
}
