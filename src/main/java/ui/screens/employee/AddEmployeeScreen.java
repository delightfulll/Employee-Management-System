package ui.screens.employee;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import auth.AccountSession;
import dao.EmployeeDAO;
import model.Employee;
import ui.common.AbstractFormScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;
import ui.screens.session.SessionDashboardScreen;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

/**
 * Form for adding a new employee (HR administrators only).
 *
 * The screen only collects and validates the input; saving is delegated to EmployeeDAO.
 * Before saving it asks the DAO whether an employee with the same e-mail or SSN already
 * exists and lets the user decide whether to continue.
 */
public final class AddEmployeeScreen extends AbstractFormScreen {
    // The signed-in administrator (needed to return to the dashboard)
    private final AccountSession session;
    // Lookup data for the drop-down lists (ID to display text), loaded before this screen opened
    private final Map<Integer, String> jobTitles;
    private final Map<Integer, String> divisions;

    // Input fields
    private JTextField first;
    private JTextField last;
    private JTextField email;
    private JTextField hireDate;
    private JTextField salary;
    private JTextField birthDate;
    private JTextField ssn;
    // Drop-down lists and the lists of IDs that match each drop-down position
    private JComboBox<String> titles;
    private JComboBox<String> divisionBox;
    private List<Integer> titleIds;
    private List<Integer> divisionIds;
    // Action buttons
    private JButton save;
    private JButton back;

    /**
     * Creates the screen.
     *
     * @param navigator the window controller
     * @param session the signed-in administrator
     * @param jobTitles available job titles (ID to name)
     * @param divisions available divisions (ID to name)
     */
    public AddEmployeeScreen(
            ScreenNavigator navigator,
            AccountSession session,
            Map<Integer, String> jobTitles,
            Map<Integer, String> divisions) {
        super(navigator);
        this.session = session;
        this.jobTitles = jobTitles;
        this.divisions = divisions;
    }

    @Override
    /**
     * Returns the heading.
     *
     * @return the title
     */
    public String title() {
        return "Add an employee";
    }

    @Override
    /**
     * Builds all input fields and drop-down lists.
     *
     * @return the form body
     */
    protected JPanel buildFormBody() {
        first = new JTextField(22);
        last = new JTextField(22);
        email = new JTextField(22);
        hireDate = new JTextField(22);
        salary = new JTextField(22);
        birthDate = new JTextField(22);
        // SSN field inserts the dashes automatically
        ssn = UiTheme.createSsnField();

        // Job title drop-down: keeps a parallel list of IDs so the selected position can be mapped back to a database ID
        titles = UiTheme.createComboBox();
        titleIds = List.copyOf(jobTitles.keySet());
        titleIds.forEach(id -> titles.addItem(id + " - " + jobTitles.get(id)));
        titles.setPreferredSize(new Dimension(
                first.getPreferredSize().width,
                Math.max(first.getPreferredSize().height, 30)));

        // Division drop-down: same technique
        divisionBox = UiTheme.createComboBox();
        divisionIds = List.copyOf(divisions.keySet());
        divisionIds.forEach(id -> divisionBox.addItem(divisions.get(id)));
        divisionBox.setPreferredSize(new Dimension(
                first.getPreferredSize().width,
                Math.max(first.getPreferredSize().height, 30)));

        // GridBagLayout aligns labels and fields in two columns
        JPanel fields = new JPanel(new GridBagLayout());
        fields.setBackground(UiTheme.WHITE);

        addAlignedRow(fields, 0, "First name", first);
        addAlignedRow(fields, 1, "Last name", last);
        addAlignedRow(fields, 2, "Email", email);
        addAlignedRow(fields, 3, "Hire date (YYYY-MM-DD)", hireDate);
        addAlignedRow(fields, 4, "Salary", salary);
        addAlignedRow(fields, 5, "Date of birth (YYYY-MM-DD)", birthDate);
        addAlignedRow(fields, 6, "SSN (XXX-XX-XXXX)", ssn);
        addAlignedRow(fields, 7, "Job title", titles);
        addAlignedRow(fields, 8, "Division", divisionBox);
        return fields;
    }

    /**
     * Adds one row (label on the left, input on the right) to a GridBagLayout panel.
     *
     * @param panel the panel to add to
     * @param row the row number
     * @param text the label text
     * @param field the input component
     */
    private static void addAlignedRow(JPanel panel, int row, String text, JComponent field) {
        JLabel label = new JLabel(text);
        label.setLabelFor(field);

        // Label column
        GridBagConstraints labelGbc = new GridBagConstraints();
        labelGbc.gridx = 0;
        labelGbc.gridy = row;
        labelGbc.anchor = GridBagConstraints.WEST;
        labelGbc.insets = new Insets(4, 0, 4, 16);
        panel.add(label, labelGbc);

        // Field column stretches to fill the width
        GridBagConstraints fieldGbc = new GridBagConstraints();
        fieldGbc.gridx = 1;
        fieldGbc.gridy = row;
        fieldGbc.weightx = 1.0;
        fieldGbc.fill = GridBagConstraints.HORIZONTAL;
        fieldGbc.anchor = GridBagConstraints.WEST;
        fieldGbc.insets = new Insets(4, 0, 4, 0);
        panel.add(field, fieldGbc);
    }

    @Override
    /**
     * Builds the Save and Cancel buttons.
     *
     * @return the action bar
     */
    protected JPanel buildActionBar() {
        save = UiTheme.createButton("Save employee");
        back = UiTheme.smallNavigationButton(
                "Cancel",
                "←",
                () -> navigator.showScreen(new SessionDashboardScreen(navigator, session)));

        save.addActionListener(event -> submit());
        return UiTheme.actions(save, back);
    }

    /**
     * Validates the form and starts the save process. Validation errors are shown to the user.
     */
    private void submit() {
        // A job title is required, so the employee cannot be added if none exist
        if (jobTitles.isEmpty()) {
            showError("Add a job title to the database before adding an employee.");
            return;
        }

        try {
            // Parse and validate dates
            LocalDate hire = LocalDate.parse(required(hireDate, "Hire date"));
            LocalDate dob = LocalDate.parse(required(birthDate, "Date of birth"));

            // Date of birth must make sense
            if (dob.isAfter(LocalDate.now()) || dob.isAfter(hire)) {
                throw new IllegalArgumentException(
                        "Date of birth cannot be after today or the hire date.");
            }

            // Salary must be a non-negative number
            BigDecimal pay = new BigDecimal(required(salary, "Salary"));
            if (pay.signum() < 0) {
                throw new IllegalArgumentException("Salary must be zero or greater.");
            }

            // SSN must be in ###-##-#### format
            String socialSecurity = requireFormattedSsn(ssn.getText());

            // Build the employee object; ID 0 is a placeholder because the database generates the real ID
            Employee employee = new Employee(
                    0,
                    required(first, "First name"),
                    required(last, "Last name"),
                    required(email, "Email"),
                    hire,
                    pay,
                    socialSecurity);

            // Translate the selected drop-down positions into database IDs
            int titleId = titleIds.get(titles.getSelectedIndex());
            Integer divisionId = divisionIds.isEmpty() || divisionBox.getSelectedIndex() < 0
                    ? null
                    : divisionIds.get(divisionBox.getSelectedIndex());

            // First check for duplicates in the background
            runRequest(
                    save,
                    () -> new EmployeeDAO().findPossibleDuplicates(
                            employee.getEmail(), employee.getSSN()),
                    matches -> {
                        if (matches.isEmpty() || confirmDuplicate(matches)) {
                            // No duplicates, or the user confirmed: save
                            // runs after this request has re-enabled its buttons
                            SwingUtilities.invokeLater(
                                    () -> saveEmployee(employee, dob, titleId, divisionId));
                        }
                    },
                    "The database could not check for existing employees.",
                    back);
        } catch (DateTimeParseException e) {
            // Convert the different kinds of input errors into friendly messages
            showError("Enter dates in YYYY-MM-DD format.");
        } catch (NumberFormatException e) {
            showError("Enter a numeric salary.");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    /**
     * Asks the user whether to add an employee although the e-mail or SSN is already used.
     *
     * @param matches descriptions of the existing employees
     * @return true if the user chose "Add anyway"
     */
    private boolean confirmDuplicate(List<String> matches) {
        // The safe choice (Cancel) is the default option
        Object[] options = {"Add anyway", "Cancel"};
        int choice = JOptionPane.showOptionDialog(
                navigator.parentFrame(),
                "These employees already use this email or SSN:\n\n"
                        + String.join("\n", matches),
                "Possible duplicate",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE,
                null,
                options,
                options[1]);
        return choice == 0;
    }

    /**
     * Saves the new employee in the background and returns to the dashboard.
     */
    private void saveEmployee(Employee employee, LocalDate dob, int titleId, Integer divisionId) {
        // Prevent leaving while the save is running
        back.setEnabled(false);
        runRequest(
                save,
                () -> new EmployeeDAO().addEmployee(employee, dob, titleId, divisionId),
                id -> {
                    showInfo("Employee added. Employee ID: " + id
                            + "\nThey can now create their account from the Employee menu.");
                    navigator.showScreen(new SessionDashboardScreen(navigator, session));
                },
                "The database could not save the employee.",
                back);
    }

    @Override
    /**
     * Returns the default (Enter) button.
     *
     * @return the save button
     */
    public JButton defaultButton() {
        return save;
    }
}