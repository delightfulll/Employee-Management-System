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

/**
 * Read-only profile page for one employee, laid out as a header banner plus four cards
 * (employment, personal, emergency contact, address).
 *
 * What is shown depends on who is looking: HR administrators see everything and get Edit and
 * Delete buttons; employees see their own full record (with an "Edit my info" button) but
 * other people's salary is hidden and their SSN cannot be revealed.
 */
public final class EmployeeDetailsScreen extends AbstractFormScreen {
    // The employee being displayed and whether it is the signed-in user's own record
    private final Employee employee;
    private final boolean ownRecord;
    // The signed-in user (decides which data and buttons are available)
    private final AccountSession session;
    // Optional custom action for Back (used by the search-results screen to return to its list)
    private final Runnable onBack;

    // The button triggered by Enter (depends on the role)
    private JButton defaultBtn;

    /**
     * Creates the details screen with the default Back behavior.
     *
     * @param navigator the window controller
     * @param employee the employee to display
     * @param ownRecord true if this is the signed-in user's own record
     * @param demographics extra demographic data (currently unused; kept for compatibility)
     * @param session the signed-in user
     */
    public EmployeeDetailsScreen(
            ScreenNavigator navigator,
            Employee employee,
            boolean ownRecord,
            Map<String, String> demographics,
            AccountSession session) {
        this(navigator, employee, ownRecord, demographics, session, null);
    }

    /**
     * Creates the details screen with a custom Back action.
     *
     * @param navigator the window controller
     * @param employee the employee to display
     * @param ownRecord true if this is the signed-in user's own record
     * @param demographics extra demographic data (currently unused; kept for compatibility)
     * @param session the signed-in user
     * @param onBack action for the Back button, or null for the default
     */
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

    /**
     * Returns the heading, which is personalized for an employee's own record.
     *
     * @return the title
     */
    @Override
    public String title() {
        if (session.role() != Role.HR_ADMIN && ownRecord) {
            return "My employee information";
        }
        return "Employee details";
    }

    /**
     * This screen draws its own banner and cards, so the standard heading and card are not used.
     *
     * @return false
     */
    @Override
    public boolean usesStandardLayout() {
        return false;
    }

    /**
     * Builds the banner and the grid of information cards.
     *
     * @return the form body
     */
    @Override
    protected JPanel buildFormBody() {
        // Only HR administrators may reveal any employee's SSN
        boolean hrAdmin = session.role() == Role.HR_ADMIN;

        // SSN is masked until the user clicks the eye button
        JLabel ssnLabel = new JLabel(maskSSN(employee.getSSN()));
        JButton eyeButton = createEyeToggleButton(ssnLabel, hrAdmin);
        JPanel ssnRow = new JPanel(new BorderLayout(8, 0));
        ssnRow.setOpaque(false);
        ssnRow.add(field("SSN", ssnLabel), BorderLayout.CENTER);
        ssnRow.add(eyeButton, BorderLayout.EAST);

        JPanel grid = new JPanel(new GridLayout(2, 2, 14, 12));
        grid.setOpaque(false);
        // Four sections in a 2x2 grid
        grid.add(section("Employment",
                field("Email", employee.getEmail()),
                field("Hire date", formatDate(employee.getHireDate())),
                // Salary is confidential: only HR, or the employee themselves, may see it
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

    /**
     * Builds the colored banner with avatar, name, job title/division and employee ID.
     *
     * @return the banner panel
     */
    private JPanel banner() {
        // Rounded accent-colored background painted manually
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
        // Circle with the person's initials
        banner.add(new JLabel(new AvatarIcon(employee.getFname(), employee.getLname(), 60)),
                BorderLayout.WEST);

        // Plain labels never interpret stored text as HTML
        JLabel name = plainLabel(displayValue(employee.getFname()) + " "
                + displayValue(employee.getLname()));
        name.setFont(new Font("Avenir Next", Font.BOLD, 22));
        name.setForeground(UiTheme.WHITE);
        JLabel id = new JLabel("ID " + employee.getEmpID());
        id.setForeground(new Color(211, 217, 232));

        // Job title and division are loaded in the background so the page opens immediately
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

    /**
     * Decides whether the salary may be displayed to the current user.
     *
     * @return true for HR administrators and for the employee's own record
     */
    private boolean canSeeSalary() {
        return session.role() == Role.HR_ADMIN
                || ownRecord
                || Integer.valueOf(employee.getEmpID()).equals(session.employeeId());
    }

    /**
     * Loads the job title and division summary in the background and puts it in a label.
     *
     * @param target the label to update
     */
    private void loadAssignment(JLabel target) {
        new SwingWorker<String, Void>() {
            // Background thread: database query
            @Override
            protected String doInBackground() throws Exception {
                return new EmployeeDAO().getAssignmentSummary(employee.getEmpID());
            }

            @Override
            // UI thread: update the label, or show a fallback text if the query failed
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

    /**
     * Builds one titled card containing several label/value rows.
     *
     * @param heading the card title
     * @param rows the rows to show
     * @return the card
     */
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

    /**
     * Builds a caption-above-value row.
     *
     * @param name the caption
     * @param value the value (null or blank shows "Not provided")
     * @return the row panel
     */
    private static JPanel field(String name, Object value) {
        JLabel label = plainLabel(displayValue(value));
        label.setToolTipText(label.getText());
        return field(name, label);
    }

    /**
     * Builds a caption-above-value row using an existing label for the value (so it can be changed later, as with the SSN).
     *
     * @param name the caption
     * @param value the label that shows the value
     * @return the row panel
     */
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

    /**
     * Formats a date for display, for example "Mar 5, 2024".
     *
     * @param date the date, or null
     * @return the formatted text, or null
     */
    private static String formatDate(LocalDate date) {
        return date == null ? null : date.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US));
    }

    /**
     * Formats a salary as US currency, for example "$52,000.00".
     *
     * @param salary the amount, or null
     * @return the formatted text, or null
     */
    private static String formatSalary(BigDecimal salary) {
        return salary == null ? null : NumberFormat.getCurrencyInstance(Locale.US).format(salary);
    }

    /**
     * Creates the small eye button that shows or hides the SSN.
     *
     * @param ssnLabel the label that displays the SSN
     * @param hrAdmin true if the viewer is an HR administrator
     * @return the button
     */
    private JButton createEyeToggleButton(JLabel ssnLabel, boolean hrAdmin) {
        JButton eyeButton = new JButton();
        eyeButton.setIcon(new UiTheme.EyeIcon(false));
        // Tooltip describes the action the button will perform
        eyeButton.setToolTipText("View SSN");
        eyeButton.setPreferredSize(new Dimension(28, 28));
        eyeButton.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        eyeButton.setBorderPainted(false);
        eyeButton.setContentAreaFilled(false);
        eyeButton.setFocusPainted(false);
        eyeButton.setOpaque(false);
        eyeButton.setCursor(new Cursor(Cursor.HAND_CURSOR));

        // Authorization: only HR or the owner of the record may reveal the SSN
        eyeButton.addActionListener(event -> {
            if (!hrAdmin && !ownRecord) {
                showError("You can only view your own full Social Security Number. "
                        + "Viewing other employees' SSNs is restricted to HR administrators.");
                return;
            }

            // Toggle between the masked and the full value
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
    /**
     * Builds the buttons. Employees get "Edit my info" for their own record, HR gets Edit and Delete.
     *
     * @return the action bar
     */
    protected JPanel buildActionBar() {
        // Back goes to the custom destination, the dashboard (own record) or the search screen
        JButton back = UiTheme.smallNavigationButton("Back", "←", () -> {
            if (onBack != null) {
                onBack.run();
            } else if (ownRecord) {
                navigator.showScreen(new SessionDashboardScreen(navigator, session));
            } else {
                navigator.showScreen(new EmployeeSearchScreen(navigator, session));
            }
        });

        // Non-HR users: own record can be edited, other records are read-only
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

        // HR users: edit and delete buttons of equal size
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

    /**
     * Makes a panel (and the panels inside it) transparent so the page background shows through.
     *
     * @param panel the panel to modify
     * @return the same panel
     */
    private static JPanel transparent(JPanel panel) {
        panel.setOpaque(false);
        for (Component child : panel.getComponents()) {
            if (child instanceof JPanel nested) {
                transparent(nested);
            }
        }
        return panel;
    }

    /**
     * Loads everything needed for editing in the background, then opens the edit form.
     *
     * @param edit the Edit button (disabled while loading)
     * @param otherButtons other buttons to disable while loading
     */
    private void loadForEdit(JButton edit, JButton... otherButtons) {
        runRequest(
                edit,
                () -> {
                    // Employee data plus the division list and the current division in one background task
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
                // Record vanished: report it and go back to search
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

    /**
     * Bundle of the data the edit form needs, so one background task can return it all.
     */
    private record EditEmployeeData(
            Employee employee,
            Map<Integer, String> divisions,
            Integer currentDivisionId) {
    }

    /**
     * Asks the user to confirm and then permanently deletes the employee.
     * A custom dialog is used so the buttons match the application theme, and "Cancel" is
     * the default so deletion cannot happen by accident.
     */
    private void confirmDeleteEmployee() {
        // Warning text; %s and %d are filled in with the employee's details
        String message = """
                Are you sure you want to permanently delete this employee?

                Employee: %s %s
                Employee ID: %d

                WARNING: This action cannot be undone.

                The employee's information, payroll history, address,
                demographic records, job-title assignments, division
                assignments, and linked employee login account will be deleted.
                """.formatted(employee.getFname(), employee.getLname(), employee.getEmpID());

        // Custom buttons in the dialog
        JButton deleteButton = UiTheme.createButton("Delete employee");
        JButton cancelButton = UiTheme.createButton("Cancel");

        // The option pane holds the message and buttons; Cancel is preselected
        JOptionPane optionPane = new JOptionPane(
                message,
                JOptionPane.WARNING_MESSAGE,
                JOptionPane.DEFAULT_OPTION,
                null,
                new Object[] { deleteButton, cancelButton },
                cancelButton);

        // Wire the buttons to close the dialog and record which one was chosen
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

        // Blocks until the dialog is closed; anything other than Delete means cancel
        dialog.setVisible(true);
        if (optionPane.getValue() != deleteButton) {
            return;
        }

        // Delete in the background, then return to search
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

    /**
     * Returns display text, with "Not provided" for null or blank values.
     *
     * @param value the value to show
     * @return text safe to display
     */
    private static String displayValue(Object value) {
        return (value == null || value.toString().isBlank()) ? "Not provided" : value.toString();
    }

    /**
     * Hides most of an SSN, showing only the last four digits (***-**-1234).
     *
     * @param ssn the stored SSN
     * @return the masked text
     */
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

    /**
     * Returns the default (Enter) button, which depends on the user's role.
     *
     * @return the default button
     */
    @Override
    public JButton defaultButton() {
        return defaultBtn;
    }
}