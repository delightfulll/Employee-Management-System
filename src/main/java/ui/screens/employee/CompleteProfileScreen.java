package ui.screens.employee;

import auth.AccountSession;
import dao.EmployeeDAO;
import model.Employee;
import ui.common.AbstractFormScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;
import ui.screens.session.SessionDashboardScreen;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;

/**
 * Form where an employee enters or updates their personal information (date of birth,
 * phone, emergency contact and address).
 *
 * It is shown automatically after sign-in when details are missing (no Cancel button),
 * or opened from the details screen to update the information (Cancel allowed).
 */
public final class CompleteProfileScreen extends AbstractFormScreen {
    // The signed-in user and the employee record being edited
    private final AccountSession session;
    private final Employee employee;
    // True when opened from the details screen (shows Cancel and returns there after saving)
    private final boolean returnToDetails;

    // Input fields
    private JTextField birthDate;
    private JTextField phone;
    private JTextField emergencyName;
    private JTextField emergencyMobile;
    private JTextField street;
    private JTextField city;
    private JTextField state;
    private JTextField zip;

    // Buttons (cancel stays null when the screen is mandatory)
    private JButton save;
    private JButton cancel;

    /**
     * Creates the screen in "mandatory completion" mode.
     *
     * @param navigator the window controller
     * @param session the signed-in employee
     * @param employee the employee's current data
     */
    public CompleteProfileScreen(
            ScreenNavigator navigator,
            AccountSession session,
            Employee employee) {
        this(navigator, session, employee, false);
    }

    /**
     * Creates the screen with a choice of mode.
     *
     * @param navigator the window controller
     * @param session the signed-in employee
     * @param employee the employee's current data
     * @param returnToDetails true to allow Cancel and return to the details screen after saving
     */
    public CompleteProfileScreen(
            ScreenNavigator navigator,
            AccountSession session,
            Employee employee,
            boolean returnToDetails) {
        super(navigator);
        this.session = session;
        this.employee = employee;
        this.returnToDetails = returnToDetails;
    }

    /**
     * Checks whether any personal detail is missing.
     *
     * @param employee the employee to check (may be null)
     * @return true if the employee still has to complete their information
     */
    public static boolean needsCompletion(Employee employee) {
        if (employee == null) {
            return false;
        }
        return employee.getDOB() == null
                || isBlank(employee.getPhone())
                || isBlank(employee.getEmergencyContactName())
                || isBlank(employee.getEmergencyContactMobile())
                || isBlank(employee.getStreetAddress())
                || isBlank(employee.getCity())
                || isBlank(employee.getState())
                || isBlank(employee.getZip());
    }

    /**
     * Checks for null or blank text.
     *
     * @param value the text to test
     * @return true if there is no real content
     */
    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /**
     * Returns the heading, depending on whether this is the first-time completion or an update.
     *
     * @return the title
     */
    @Override
    public String title() {
        return returnToDetails ? "Update my personal information" : "Complete your personal information";
    }

    /**
     * Builds the fields, pre-filled with any existing data.
     *
     * @return the form body
     */
    @Override
    protected JPanel buildFormBody() {
        birthDate = new JTextField(
                // Phone, mobile and ZIP fields format and limit input automatically
                employee.getDOB() == null ? "" : employee.getDOB().toString(), 22);
        phone = UiTheme.createPhoneField(valueOrEmpty(employee.getPhone()));
        emergencyName = new JTextField(valueOrEmpty(employee.getEmergencyContactName()), 22);
        emergencyMobile = UiTheme.createPhoneField(valueOrEmpty(employee.getEmergencyContactMobile()));
        street = new JTextField(valueOrEmpty(employee.getStreetAddress()), 22);
        city = new JTextField(valueOrEmpty(employee.getCity()), 22);
        state = new JTextField(valueOrEmpty(employee.getState()), 22);
        zip = UiTheme.createZipField(valueOrEmpty(employee.getZip()));

        // Two columns: label and field
        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 6));
        UiTheme.addField(fields, "Date of birth (YYYY-MM-DD)", birthDate);
        UiTheme.addField(fields, "Phone (XXX-XXX-XXXX)", phone);
        UiTheme.addField(fields, "Emergency contact name", emergencyName);
        UiTheme.addField(fields, "Emergency contact mobile (XXX-XXX-XXXX)", emergencyMobile);
        UiTheme.addField(fields, "Street address", street);
        UiTheme.addField(fields, "City", city);
        UiTheme.addField(fields, "State abbreviation", state);
        UiTheme.addField(fields, "ZIP code (5 digits)", zip);

        // Reminder text shown only when the form is mandatory
        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setBackground(UiTheme.WHITE);
        if (!returnToDetails) {
            JLabel prompt = new JLabel(
                    "Some of your demographic or contact details are missing. Please fill them in below.");
            prompt.setForeground(UiTheme.ACCENT);
            prompt.setFont(UiTheme.BOLD_FONT);
            body.add(prompt, BorderLayout.NORTH);
        }
        body.add(fields, BorderLayout.CENTER);
        return body;
    }

    /**
     * Builds the Save button, and a Cancel button when the form is optional.
     *
     * @return the action bar
     */
    @Override
    protected JPanel buildActionBar() {
        save = UiTheme.createButton("Save & continue");
        save.addActionListener(event -> submit());

        // Mandatory mode: only Save is offered
        if (!returnToDetails) {
            cancel = null;
            return UiTheme.actions(save);
        }

        cancel = UiTheme.smallNavigationButton(
                "Cancel",
                "←",
                () -> navigator.showScreen(new EmployeeDetailsScreen(
                        navigator, employee, true, Map.of(), session)));
        return UiTheme.actions(save, cancel);
    }

    /**
     * Validates all fields and saves them in the background.
     */
    private void submit() {
        try {
            // All fields are required here
            LocalDate dob = LocalDate.parse(required(birthDate, "Date of birth"));
            if (dob.isAfter(LocalDate.now())) {
                throw new IllegalArgumentException("Date of birth cannot be in the future.");
            }

            // Copy the validated values into the employee object
            employee.setDOB(dob);
            employee.setPhone(requireFormattedPhone(required(phone, "Phone"), "Phone"));
            employee.setEmergencyContactName(required(emergencyName, "Emergency contact name"));
            employee.setEmergencyContactMobile(requireFormattedPhone(
                    required(emergencyMobile, "Emergency contact mobile"),
                    "Emergency contact mobile"));
            employee.setStreetAddress(required(street, "Street address"));
            employee.setCity(required(city, "City"));
            employee.setState(required(state, "State abbreviation"));
            employee.setZip(requireValidZip(required(zip, "ZIP code")));

            // Save, then reload the employee so the next screen shows exactly what is stored
            runRequest(
                    save,
                    () -> {
                        EmployeeDAO dao = new EmployeeDAO();
                        dao.updatePersonalDetails(employee);
                        return dao.getEmployeeForEdit(employee.getEmpID());
                    },
                    refreshed -> {
                        // Return to the details screen or go to the dashboard, depending on how the screen was opened
                        Employee updated = refreshed != null ? refreshed : employee;
                        showInfo("Your personal information has been saved.");
                        if (returnToDetails) {
                            navigator.showScreen(new EmployeeDetailsScreen(
                                    navigator, updated, true, Map.of(), session));
                        } else {
                            navigator.showScreen(new SessionDashboardScreen(navigator, session));
                        }
                    },
                    "Could not save your personal information.",
                    cancel);
        } catch (DateTimeParseException e) {
            // Format errors are shown as friendly messages
            showError("Enter date of birth in YYYY-MM-DD format.");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    /**
     * Returns the default (Enter) button.
     *
     * @return the save button
     */
    @Override
    public JButton defaultButton() {
        return save;
    }
}
