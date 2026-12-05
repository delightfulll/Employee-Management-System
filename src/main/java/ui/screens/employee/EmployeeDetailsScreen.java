package ui.screens.employee;

import java.util.concurrent.ExecutionException;
import javax.swing.SwingWorker;
import auth.AccountSession;
import auth.AccountSession.Role;
import dao.EmployeeDAO;
import model.Employee;
import ui.common.AbstractFormScreen;
import ui.common.AvatarIcon;
import ui.common.Card;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;
import ui.screens.session.SessionDashboardScreen;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import java.util.Map;

public final class EmployeeDetailsScreen extends AbstractFormScreen {
    private final Employee employee;
    private final boolean ownRecord;
    private final AccountSession session;
    private final Runnable onBack;

    private JButton defaultBtn;

    public EmployeeDetailsScreen(
            ScreenNavigator navigator,
            Employee employee,
            boolean ownRecord,
            Map<String, String> demographics,
            AccountSession session) {
        this(navigator, employee, ownRecord, demographics, session, null);
    }

    public EmployeeDetailsScreen(
            ScreenNavigator navigator,
            Employee employee,
            boolean ownRecord,
            Map<String, String> demographics,
            AccountSession session,
            Runnable onBack) {
        super(navigator);
        this.employee = employee;
        this.ownRecord = ownRecord;
        this.session = session;
        this.onBack = onBack;
    }

    @Override
    public String title() {
        if (session.role() != Role.HR_ADMIN && ownRecord) {
            return "My employee information";
        }
        return "Employee details";
    }

    @Override
    public boolean usesStandardLayout() {
        return false;
    }

    @Override
    protected JPanel buildFormBody() {
        boolean hrAdmin = session.role() == Role.HR_ADMIN;

        JLabel ssnLabel = new JLabel(maskSSN(employee.getSSN()));
        JButton eyeButton = createEyeToggleButton(ssnLabel, hrAdmin);
        JPanel ssnRow = new JPanel(new BorderLayout(8, 0));
        ssnRow.setOpaque(false);
        ssnRow.add(field("SSN", ssnLabel), BorderLayout.CENTER);
        ssnRow.add(eyeButton, BorderLayout.EAST);

        JPanel grid = new JPanel(new GridLayout(2, 2, 14, 12));
        grid.setOpaque(false);
        grid.add(section("Employment",
                field("Email", employee.getEmail()),
                field("Hire date", formatDate(employee.getHireDate())),
                field("Salary", canSeeSalary()
                        ? formatSalary(employee.getSalary())
                        : "Restricted")));
        grid.add(section("Personal",
                field("Date of birth", formatDate(employee.getDOB())),
                field("Phone", employee.getPhone()),
                ssnRow));
        grid.add(section("Emergency contact",
                field("Name", employee.getEmergencyContactName()),
                field("Mobile", employee.getEmergencyContactMobile())));
        grid.add(section("Address",
                field("Street", employee.getStreetAddress()),
                field("City and state", displayValue(employee.getCity()) + ", "
                        + displayValue(employee.getState())),
                field("ZIP code", employee.getZip())));
        grid.setPreferredSize(new Dimension(580, grid.getPreferredSize().height));

        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setOpaque(false);
        page.add(banner(), BorderLayout.NORTH);
        page.add(grid, BorderLayout.CENTER);
        return page;
    }

    private JPanel banner() {
        JPanel banner = new JPanel(new BorderLayout(16, 0)) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g2 = (Graphics2D) graphics.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UiTheme.ACCENT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g2.dispose();
            }
        };
        banner.setOpaque(false);
        banner.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        banner.add(new JLabel(new AvatarIcon(employee.getFname(), employee.getLname(), 60)),
                BorderLayout.WEST);

        JLabel name = plainLabel(displayValue(employee.getFname()) + " "
                + displayValue(employee.getLname()));
        name.setFont(new Font("Avenir Next", Font.BOLD, 22));
        name.setForeground(UiTheme.WHITE);
        JLabel id = new JLabel("ID " + employee.getEmpID());
        id.setForeground(new Color(211, 217, 232));

        JLabel assignment = plainLabel(" ");
        assignment.setForeground(new Color(211, 217, 232));
        loadAssignment(assignment);

        JPanel text = new JPanel(new GridLayout(3, 1));
        text.setOpaque(false);
        text.add(name);
        text.add(assignment);
        text.add(id);
        banner.add(text, BorderLayout.CENTER);
        return banner;
    }

    private boolean canSeeSalary() {
        return session.role() == Role.HR_ADMIN
                || ownRecord
                || Integer.valueOf(employee.getEmpID()).equals(session.employeeId());
    }

    private void loadAssignment(JLabel target) {
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return new EmployeeDAO().getAssignmentSummary(employee.getEmpID());
            }

            @Override
            protected void done() {
                try {
                    target.setText(get());
                    target.setToolTipText(target.getText());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    e.getCause().printStackTrace();
                    target.setText("Job title unavailable");
                }
            }
        }.execute();
    }

    private static JPanel section(String heading, JComponent... rows) {
        JPanel stack = new JPanel();
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.setOpaque(false);

        JLabel title = new JLabel(heading);
        title.setFont(new Font("Avenir Next", Font.BOLD, 15));
        title.setForeground(UiTheme.ACCENT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(title);
        for (JComponent row : rows) {
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
            stack.add(Box.createVerticalStrut(8));
            stack.add(row);
        }

        Card card = new Card(new BorderLayout(), 14);
        card.add(stack, BorderLayout.NORTH);
        return card;
    }

    private static JPanel field(String name, Object value) {
        JLabel label = plainLabel(displayValue(value));
        label.setToolTipText(label.getText());
        return field(name, label);
    }

    private static JPanel field(String name, JLabel value) {
        JLabel caption = new JLabel(name);
        caption.setFont(UiTheme.REGULAR_FONT.deriveFont(12f));
        caption.setForeground(new Color(95, 103, 119));
        value.setFont(UiTheme.BOLD_FONT);

        JPanel panel = new JPanel(new GridLayout(2, 1));
        panel.setOpaque(false);
        panel.add(caption);
        panel.add(value);
        return panel;
    }

    /** Label that never interprets stored text as HTML. */
    private static JLabel plainLabel(String text) {
        JLabel label = new JLabel();
        label.putClientProperty("html.disable", true);
        label.setText(text);
        return label;
    }

    private static String formatDate(LocalDate date) {
        return date == null ? null : date.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US));
    }

    private static String formatSalary(BigDecimal salary) {
        return salary == null ? null : NumberFormat.getCurrencyInstance(Locale.US).format(salary);
    }

    private JButton createEyeToggleButton(JLabel ssnLabel, boolean hrAdmin) {
        JButton eyeButton = new JButton();
        eyeButton.setIcon(new UiTheme.EyeIcon(false));
        eyeButton.setToolTipText("View SSN");
        eyeButton.setPreferredSize(new Dimension(28, 28));
        eyeButton.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        eyeButton.setBorderPainted(false);
        eyeButton.setContentAreaFilled(false);
        eyeButton.setFocusPainted(false);
        eyeButton.setOpaque(false);
        eyeButton.setCursor(new Cursor(Cursor.HAND_CURSOR));

        eyeButton.addActionListener(event -> {
            if (!hrAdmin && !ownRecord) {
                showError("You can only view your own full Social Security Number. "
                        + "Viewing other employees' SSNs is restricted to HR administrators.");
                return;
            }

            boolean currentlyMasked = ssnLabel.getText().equals(maskSSN(employee.getSSN()));
            if (currentlyMasked) {
                ssnLabel.setText(displayValue(employee.getSSN()));
                eyeButton.setIcon(new UiTheme.EyeIcon(true));
                eyeButton.setToolTipText("Hide SSN");
            } else {
                ssnLabel.setText(maskSSN(employee.getSSN()));
                eyeButton.setIcon(new UiTheme.EyeIcon(false));
                eyeButton.setToolTipText("View SSN");
            }
        });
        return eyeButton;
    }

    @Override
    protected JPanel buildActionBar() {
        JButton back = UiTheme.smallNavigationButton("Back", "←", () -> {
            if (onBack != null) {
                onBack.run();
            } else if (ownRecord) {
                navigator.showScreen(new SessionDashboardScreen(navigator, session));
            } else {
                navigator.showScreen(new EmployeeSearchScreen(navigator, session));
            }
        });

        if (session.role() != Role.HR_ADMIN) {
            if (ownRecord) {
                JButton editMyInfo = UiTheme.createButton("Edit my info");
                editMyInfo.addActionListener(event -> navigator.showScreen(
                        new CompleteProfileScreen(navigator, session, employee, true)));
                defaultBtn = editMyInfo;
                return transparent(UiTheme.actions(editMyInfo, back));
            }
            defaultBtn = back;
            return transparent(UiTheme.actions(back));
        }

        JButton edit = UiTheme.createButton("Edit employee");
        JButton delete = UiTheme.createButton("Delete employee");

        Dimension buttonSize = new Dimension(180, 45);
        edit.setPreferredSize(buttonSize);
        edit.setMinimumSize(buttonSize);
        edit.setMaximumSize(buttonSize);
        delete.setPreferredSize(buttonSize);
        delete.setMinimumSize(buttonSize);
        delete.setMaximumSize(buttonSize);

        edit.addActionListener(event -> loadForEdit(edit, back, delete));
        delete.addActionListener(event -> confirmDeleteEmployee());

        defaultBtn = edit;
        return transparent(UiTheme.actions(edit, delete, back));
    }

    private static JPanel transparent(JPanel panel) {
        panel.setOpaque(false);
        for (Component child : panel.getComponents()) {
            if (child instanceof JPanel nested) {
                transparent(nested);
            }
        }
        return panel;
    }

    private void loadForEdit(JButton edit, JButton... otherButtons) {
        runRequest(
                edit,
                () -> {
                    EmployeeDAO dao = new EmployeeDAO();
                    Employee loaded = dao.getEmployeeForEdit(employee.getEmpID());
                    if (loaded == null) {
                        return null;
                    }
                    return new EditEmployeeData(
                            loaded,
                            dao.getDivisions(),
                            dao.getEmployeeDivisionId(employee.getEmpID()));
                },
                data -> {
                    if (data == null) {
                        showError("The employee record could not be found.");
                        navigator.showScreen(new EmployeeSearchScreen(navigator, session));
                    } else {
                        navigator.showScreen(new EditEmployeeScreen(
                                navigator,
                                data.employee(),
                                session,
                                data.divisions(),
                                data.currentDivisionId()));
                    }
                },
                "The employee information could not be loaded.",
                otherButtons);
    }

    private record EditEmployeeData(
            Employee employee,
            Map<Integer, String> divisions,
            Integer currentDivisionId) {
    }

    private void confirmDeleteEmployee() {
        String message = """
                Are you sure you want to permanently delete this employee?

                Employee: %s %s
                Employee ID: %d

                WARNING: This action cannot be undone.

                The employee's information, payroll history, address,
                demographic records, job-title assignments, division
                assignments, and linked employee login account will be deleted.
                """.formatted(employee.getFname(), employee.getLname(), employee.getEmpID());

        JButton deleteButton = UiTheme.createButton("Delete employee");
        JButton cancelButton = UiTheme.createButton("Cancel");

        JOptionPane optionPane = new JOptionPane(
                message,
                JOptionPane.WARNING_MESSAGE,
                JOptionPane.DEFAULT_OPTION,
                null,
                new Object[] { deleteButton, cancelButton },
                cancelButton);

        JDialog dialog = optionPane.createDialog(
                navigator.parentFrame(),
                "Confirm permanent employee deletion");

        deleteButton.addActionListener(event -> {
            optionPane.setValue(deleteButton);
            dialog.dispose();
        });
        cancelButton.addActionListener(event -> {
            optionPane.setValue(cancelButton);
            dialog.dispose();
        });

        dialog.setVisible(true);
        if (optionPane.getValue() != deleteButton) {
            return;
        }

        runRequest(
                deleteButton,
                () -> new EmployeeDAO().deleteEmployee(employee.getEmpID()),
                deleted -> {
                    if (deleted) {
                        showInfo("Employee " + employee.getEmpID()
                                + " and associated records were permanently deleted.");
                        navigator.showScreen(new EmployeeSearchScreen(navigator, session));
                    } else {
                        showError("The employee record could not be found or was already deleted.");
                    }
                },
                "The employee could not be deleted. No partial deletion was committed.");
    }

    private static String displayValue(Object value) {
        return (value == null || value.toString().isBlank()) ? "Not provided" : value.toString();
    }

    private static String maskSSN(String ssn) {
        if (ssn == null || ssn.isBlank()) {
            return "Not provided";
        }
        String digits = ssn.replaceAll("[^0-9]", "");
        if (digits.length() != 9) {
            return "*********";
        }
        return "***-**-" + digits.substring(5);
    }

    @Override
    public JButton defaultButton() {
        return defaultBtn;
    }
}