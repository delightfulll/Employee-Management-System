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
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ViewEmployeesScreen extends AbstractFormScreen {
    private final AccountSession session;
    private final List<TitleMember> members;
    private JButton back;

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
        JPanel list = new JPanel();
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setBackground(UiTheme.WHITE);
        list.setBorder(BorderFactory.createEmptyBorder(4, 4, 8, 8));

        if (session.role() != Role.HR_ADMIN) {
            JLabel restricted = new JLabel("This view is restricted to HR administrators.");
            restricted.setForeground(UiTheme.FOREGROUND);
            list.add(restricted);
            return wrapInScrollPane(list);
        }

        if (members.isEmpty()) {
            JLabel empty = new JLabel("No employees found.");
            empty.setForeground(UiTheme.FOREGROUND);
            list.add(empty);
            return wrapInScrollPane(list);
        }

        Map<String, List<TitleMember>> grouped = new LinkedHashMap<>();
        for (TitleMember member : members) {
            grouped.computeIfAbsent(member.title(), ignored -> new ArrayList<>()).add(member);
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
            list.add(roleHeader);
            list.add(Box.createVerticalStrut(6));

            for (TitleMember member : entry.getValue()) {
                JButton rowButton = createEmployeeRowButton(member);
                list.add(rowButton);
                list.add(Box.createVerticalStrut(4));
            }
            list.add(Box.createVerticalStrut(6));
        }

        return wrapInScrollPane(list);
    }

    private JPanel wrapInScrollPane(JPanel content) {
        JScrollPane scroll = new JScrollPane(content);
        scroll.setPreferredSize(new Dimension(560, 380));
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel wrapper = new JPanel(new java.awt.BorderLayout());
        wrapper.setBackground(UiTheme.WHITE);
        wrapper.add(scroll, java.awt.BorderLayout.CENTER);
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
