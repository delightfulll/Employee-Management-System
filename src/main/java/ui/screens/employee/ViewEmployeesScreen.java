package ui.screens.employee;

import auth.AccountSession;
import auth.AccountSession.Role;
import dao.EmployeeDAO;
import reports.MySqlReportRepository;
import reports.ReportRepository.TitleMember;
import ui.common.AbstractFormScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;
import ui.screens.session.SessionDashboardScreen;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ViewEmployeesScreen extends AbstractFormScreen {
    private static final String ALL_TITLES = "All job titles";

    private final AccountSession session;
    private final List<TitleMember> members;
    private JButton back;
    private JPanel listPanel;

    public ViewEmployeesScreen(
            ScreenNavigator navigator,
            AccountSession session,
            List<TitleMember> members) {
        super(navigator);
        this.session = session;
        this.members = members;
    }

    @Override
    public String title() {
        return "All employees by job title";
    }

    @Override
    protected JPanel buildFormBody() {
        listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(UiTheme.WHITE);
        listPanel.setBorder(BorderFactory.createEmptyBorder(4, 4, 8, 8));

        if (session.role() != Role.HR_ADMIN) {
            JLabel restricted = new JLabel("This view is restricted to HR administrators.");
            restricted.setForeground(UiTheme.FOREGROUND);
            listPanel.add(restricted);
            return wrapInScrollPane(null, listPanel);
        }

        if (members.isEmpty()) {
            JLabel empty = new JLabel("No employees found.");
            empty.setForeground(UiTheme.FOREGROUND);
            listPanel.add(empty);
            return wrapInScrollPane(null, listPanel);
        }

        JComboBox<String> titleFilter = UiTheme.createComboBox();
        titleFilter.addItem(ALL_TITLES);
        Set<String> distinctTitles = new LinkedHashSet<>();
        for (TitleMember member : members) {
            distinctTitles.add(member.title());
        }
        distinctTitles.forEach(titleFilter::addItem);
        titleFilter.setPreferredSize(new Dimension(260, 30));

        JPanel filterBar = new JPanel(new BorderLayout(10, 0));
        filterBar.setBackground(UiTheme.WHITE);
        filterBar.add(new JLabel("Filter by job title"), BorderLayout.WEST);
        filterBar.add(titleFilter, BorderLayout.CENTER);

        titleFilter.addActionListener(event ->
                populateList((String) titleFilter.getSelectedItem()));

        populateList(ALL_TITLES);
        return wrapInScrollPane(filterBar, listPanel);
    }

    private void populateList(String selectedTitle) {
        listPanel.removeAll();

        Map<String, List<TitleMember>> grouped = new LinkedHashMap<>();
        for (TitleMember member : members) {
            if (ALL_TITLES.equals(selectedTitle) || member.title().equals(selectedTitle)) {
                grouped.computeIfAbsent(member.title(), ignored -> new ArrayList<>()).add(member);
            }
        }

        for (Map.Entry<String, List<TitleMember>> entry : grouped.entrySet()) {
            JLabel roleHeader = new JLabel(entry.getKey() + " (" + entry.getValue().size() + ")");
            roleHeader.setFont(new Font("Avenir Next", Font.BOLD, 16));
            roleHeader.setForeground(UiTheme.ACCENT);
            roleHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
            roleHeader.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                    BorderFactory.createEmptyBorder(10, 2, 4, 2)));
            roleHeader.setMaximumSize(new Dimension(Integer.MAX_VALUE, roleHeader.getPreferredSize().height));
            listPanel.add(roleHeader);
            listPanel.add(Box.createVerticalStrut(6));

            for (TitleMember member : entry.getValue()) {
                JButton rowButton = createEmployeeRowButton(member);
                listPanel.add(rowButton);
                listPanel.add(Box.createVerticalStrut(4));
            }
            listPanel.add(Box.createVerticalStrut(6));
        }

        listPanel.revalidate();
        listPanel.repaint();
    }

    private JPanel wrapInScrollPane(JPanel filterBar, JPanel content) {
        JScrollPane scroll = new JScrollPane(content);
        scroll.setPreferredSize(new Dimension(560, 360));
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel wrapper = new JPanel(new BorderLayout(0, 10));
        wrapper.setBackground(UiTheme.WHITE);
        if (filterBar != null) {
            wrapper.add(filterBar, BorderLayout.NORTH);
        }
        wrapper.add(scroll, BorderLayout.CENTER);
        return wrapper;
    }

    private JButton createEmployeeRowButton(TitleMember member) {
        String label = member.firstName() + " " + member.lastName()
                + "  —  ID " + member.employeeId();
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
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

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

        button.addActionListener(event -> openProfile(member.employeeId(), button));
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
                                () -> reloadAndShow(trigger)));
                    }
                },
                "The employee information could not be loaded.",
                back);
    }

    private void reloadAndShow(JButton trigger) {
        runRequest(
                trigger,
                () -> new MySqlReportRepository().employeesByTitle(),
                refreshed -> navigator.showScreen(
                        new ViewEmployeesScreen(navigator, session, refreshed)),
                "Could not load the employee list.");
    }

    @Override
    protected JPanel buildActionBar() {
        back = UiTheme.smallNavigationButton(
                "Back",
                "←",
                () -> navigator.showScreen(new SessionDashboardScreen(navigator, session)));
        return UiTheme.actions(back);
    }

    @Override
    public JButton defaultButton() {
        return back;
    }
}
