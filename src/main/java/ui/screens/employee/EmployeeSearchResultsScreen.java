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

public final class EmployeeSearchResultsScreen extends AbstractFormScreen {
    private final AccountSession session;
    private final String subtitle;
    private final List<EmployeeSearchResult> results;
    private JButton back;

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

    @Override
    public String title() {
        return "Matching employees (" + results.size() + ")";
    }

    @Override
    protected JPanel buildFormBody() {
        JPanel list = new JPanel();
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setBackground(UiTheme.WHITE);
        list.setBorder(BorderFactory.createEmptyBorder(4, 4, 8, 8));

        if (subtitle != null && !subtitle.isBlank()) {
            JLabel info = new JLabel(subtitle);
            info.setFont(UiTheme.BOLD_FONT);
            info.setForeground(UiTheme.ACCENT);
            info.setAlignmentX(Component.LEFT_ALIGNMENT);
            info.setBorder(BorderFactory.createEmptyBorder(4, 2, 10, 2));
            list.add(info);
        }

        for (EmployeeSearchResult result : results) {
            JButton rowButton = createRowButton(result);
            list.add(rowButton);
            list.add(Box.createVerticalStrut(6));
        }

        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(560, 340));
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(UiTheme.WHITE);
        wrapper.add(scroll, BorderLayout.CENTER);
        return wrapper;
    }

    private JButton createRowButton(EmployeeSearchResult result) {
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

        button.addActionListener(event -> openProfile(emp.getEmpID(), button));
        return button;
    }

    private void openProfile(int employeeId, JButton trigger) {
        runRequest(
                trigger,
                () -> new EmployeeDAO().getEmployeeForEdit(employeeId),
                loaded -> {
                    if (loaded == null) {
                        showError("The employee record could not be found.");
                    } else {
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

    @Override
    protected JPanel buildActionBar() {
        back = UiTheme.smallNavigationButton(
                "Back",
                "←",
                () -> navigator.showScreen(new EmployeeSearchScreen(navigator, session)));
        return UiTheme.actions(back);
    }

    @Override
    public JButton defaultButton() {
        return back;
    }
}
