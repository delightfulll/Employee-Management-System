package ui.screens.employee;

import auth.AccountSession;
import auth.AccountSession.Role;
import dao.EmployeeDAO;
import model.Employee;
import ui.common.AbstractFormScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;
import ui.screens.session.SessionDashboardScreen;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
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
    protected JPanel buildFormBody() {
        boolean hrAdmin = session.role() == Role.HR_ADMIN;

        JEditorPane output = new JEditorPane("text/html", formatEmployeeDetailsHtml(employee));
        output.setEditable(false);
        output.setBackground(UiTheme.WHITE);
        output.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        output.setCaretPosition(0);

        JScrollPane scroll = new JScrollPane(output);
        scroll.setPreferredSize(new Dimension(560, 380));

        JPanel fields = new JPanel(new BorderLayout(0, 8));
        fields.add(scroll, BorderLayout.CENTER);

        JLabel ssnLabel = new JLabel(maskSSN(employee.getSSN()));
        JButton eyeButton = createEyeToggleButton(ssnLabel, hrAdmin);

        JPanel ssnPanel = new JPanel(new BorderLayout(8, 0));
        ssnPanel.add(new JLabel("SSN:"), BorderLayout.WEST);
        ssnPanel.add(ssnLabel, BorderLayout.CENTER);
        ssnPanel.add(eyeButton, BorderLayout.EAST);

        fields.add(ssnPanel, BorderLayout.SOUTH);
        return fields;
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
                return UiTheme.actions(editMyInfo, back);
            }
            defaultBtn = back;
            return UiTheme.actions(back);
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
        return UiTheme.actions(edit, delete, back);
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

    private static String formatEmployeeDetailsHtml(Employee employee) {
        return """
                <html>
                <body style="font-family: 'Avenir Next', sans-serif; font-size: 13px; color: #233044; margin: 0;">
                <p style="margin-top: 0;"><b>EMPLOYEE INFORMATION</b></p>
                <p>
                Employee ID: %s<br>
                First name: %s<br>
                Last name: %s<br>
                Email: %s<br>
                Hire date: %s<br>
                Salary: %s
                </p>

                <p><b>PERSONAL INFORMATION</b></p>
                <p>
                Date of birth: %s<br>
                Phone: %s
                </p>

                <p><b>EMERGENCY CONTACT</b></p>
                <p>
                Contact name: %s<br>
                Contact mobile: %s
                </p>

                <p><b>ADDRESS INFORMATION</b></p>
                <p style="margin-bottom: 0;">
                Street address: %s<br>
                City: %s<br>
                State: %s<br>
                ZIP code: %s
                </p>
                </body>
                </html>
                """.formatted(
                employee.getEmpID(),
                escapeHtml(displayValue(employee.getFname())),
                escapeHtml(displayValue(employee.getLname())),
                escapeHtml(displayValue(employee.getEmail())),
                escapeHtml(displayValue(employee.getHireDate())),
                escapeHtml(displayValue(employee.getSalary())),
                escapeHtml(displayValue(employee.getDOB())),
                escapeHtml(displayValue(employee.getPhone())),
                escapeHtml(displayValue(employee.getEmergencyContactName())),
                escapeHtml(displayValue(employee.getEmergencyContactMobile())),
                escapeHtml(displayValue(employee.getStreetAddress())),
                escapeHtml(displayValue(employee.getCity())),
                escapeHtml(displayValue(employee.getState())),
                escapeHtml(displayValue(employee.getZip())));
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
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
