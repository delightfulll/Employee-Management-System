package ui.screens.employee;

import auth.AccountSession;
import dao.EmployeeDAO;
import model.Employee;
import ui.common.AbstractFormScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Form for an HR administrator to edit every field of an employee, including salary,
 * personal details, address and division.
 *
 * Validation happens here; saving is delegated to EmployeeDAO.updateEmployee, which writes
 * all changes in one transaction.
 */
public final class EditEmployeeScreen extends AbstractFormScreen {
    // The employee being edited and the signed-in administrator
    private final Employee employee;
    private final AccountSession session;
    // Divisions available in the drop-down and the employee's current division (null if none)
    private final Map<Integer, String> divisions;
    private final Integer currentDivisionId;

    // Input fields
    private JTextField first;
    private JTextField last;
    private JTextField email;
    private JTextField hireDate;
    private JTextField salary;
    private JTextField ssn;
    private JTextField birthDate;
    private JTextField phone;
    private JTextField emergencyName;
    private JTextField emergencyMobile;
    private JTextField street;
    private JTextField city;
    private JTextField state;
    private JTextField zip;
    // Division drop-down and the list of IDs matching each position (index 0 = unassigned)
    private JComboBox<String> divisionBox;
    private List<Integer> divisionIds;

    // Action buttons
    private JButton save;
    private JButton cancel;

    /**
     * Creates the screen.
     *
     * @param navigator the window controller
     * @param employee the employee to edit
     * @param session the signed-in administrator
     * @param divisions all divisions (ID to name)
     * @param currentDivisionId the employee's current division, or null
     */
    public EditEmployeeScreen(
            ScreenNavigator navigator,
            Employee employee,
            AccountSession session,
            Map<Integer, String> divisions,
            Integer currentDivisionId) {
        super(navigator);
        this.employee = employee;
        this.session = session;
        this.divisions = divisions;
        this.currentDivisionId = currentDivisionId;
    }

    /**
     * Returns the heading including the employee ID.
     *
     * @return the title
     */
    @Override
    public String title() {
        return "Edit employee | ID " + employee.getEmpID();
    }

    /**
     * Builds the fields, pre-filled with the employee's current data.
     *
     * @return the form body
     */
    @Override
    protected JPanel buildFormBody() {
        // Text fields start with the current values (null values become empty text)
        first = new JTextField(employee.getFname(), 22);
        last = new JTextField(employee.getLname(), 22);
        email = new JTextField(employee.getEmail(), 22);
        hireDate = new JTextField(
                employee.getHireDate() == null ? "" : employee.getHireDate().toString(), 22);
        salary = new JTextField(
                employee.getSalary() == null ? "" : employee.getSalary().toString(), 22);
        ssn = UiTheme.createSsnField(valueOrEmpty(employee.getSSN()));
        birthDate = new JTextField(
                employee.getDOB() == null ? "" : employee.getDOB().toString(), 22);
        phone = UiTheme.createPhoneField(valueOrEmpty(employee.getPhone()));
        emergencyName = new JTextField(valueOrEmpty(employee.getEmergencyContactName()), 22);
        emergencyMobile = UiTheme.createPhoneField(valueOrEmpty(employee.getEmergencyContactMobile()));
        street = new JTextField(valueOrEmpty(employee.getStreetAddress()), 22);
        city = new JTextField(valueOrEmpty(employee.getCity()), 22);
        state = new JTextField(valueOrEmpty(employee.getState()), 22);
        zip = UiTheme.createZipField(valueOrEmpty(employee.getZip()));

        // Division drop-down: first entry means "no division", then every division; the current one is selected
        divisionBox = UiTheme.createComboBox();
        divisionIds = new ArrayList<>();
        divisionBox.addItem("— Unassigned —");
        divisionIds.add(null);
        int selectedIndex = 0;
        for (Map.Entry<Integer, String> entry : divisions.entrySet()) {
            divisionIds.add(entry.getKey());
            divisionBox.addItem(entry.getValue());
            if (entry.getKey().equals(currentDivisionId)) {
                selectedIndex = divisionIds.size() - 1;
            }
        }
        divisionBox.setSelectedIndex(selectedIndex);
        divisionBox.setPreferredSize(new Dimension(
                first.getPreferredSize().width,
                Math.max(first.getPreferredSize().height, 30)));

        // Two-column grid: label and field
        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 6));
        UiTheme.addField(fields, "First name", first);
        UiTheme.addField(fields, "Last name", last);
        UiTheme.addField(fields, "Email", email);
        UiTheme.addField(fields, "Hire date (YYYY-MM-DD)", hireDate);
        UiTheme.addField(fields, "Salary", salary);
        UiTheme.addField(fields, "SSN (XXX-XX-XXXX)", ssn);
        UiTheme.addField(fields, "Date of birth (YYYY-MM-DD)", birthDate);
        UiTheme.addField(fields, "Phone", phone);
        UiTheme.addField(fields, "Emergency contact name", emergencyName);
        UiTheme.addField(fields, "Emergency contact mobile", emergencyMobile);
        UiTheme.addField(fields, "Street address", street);
        UiTheme.addField(fields, "City", city);
        UiTheme.addField(fields, "State abbreviation", state);
        UiTheme.addField(fields, "ZIP code", zip);
        UiTheme.addField(fields, "Division", divisionBox);

        // The long form scrolls so it fits on small screens
        JScrollPane scroll = new JScrollPane(fields);
        scroll.setPreferredSize(new Dimension(570, 430));

        JPanel content = new JPanel(new BorderLayout());
        content.add(scroll, BorderLayout.CENTER);
        return content;
    }

    /**
     * Builds the Save and Cancel buttons.
     *
     * @return the action bar
     */
    @Override
    protected JPanel buildActionBar() {
        save = UiTheme.createButton("Save changes");
        // Cancel returns to the details screen without saving
        cancel = UiTheme.smallNavigationButton(
                "Cancel",
                "←",
                () -> navigator.showScreen(new EmployeeDetailsScreen(
                        navigator, employee, false, Map.of(), session)));

        save.addActionListener(event -> submit());
        return UiTheme.actions(save, cancel);
    }

    /**
     * Validates all fields, copies them into the employee object and saves in the background.
     */
    private void submit() {
        try {
            // Required core fields
            employee.setFname(required(first, "First name"));
            employee.setLname(required(last, "Last name"));
            employee.setEmail(required(email, "Email"));
            employee.setHireDate(LocalDate.parse(required(hireDate, "Hire date")));

            // Salary must be a non-negative number
            BigDecimal pay = new BigDecimal(required(salary, "Salary"));
            if (pay.signum() < 0) {
                throw new IllegalArgumentException("Salary must be zero or greater.");
            }
            employee.setSalary(pay);

            // SSN format check
            String socialSecurity = requireFormattedSsn(required(ssn, "SSN"));
            employee.setSSN(socialSecurity);

            // Optional personal details: blank is allowed, but anything entered must be valid
            String dobText = birthDate.getText().strip();
            LocalDate dob = dobText.isEmpty() ? null : LocalDate.parse(dobText);
            if (dob != null && dob.isAfter(LocalDate.now())) {
                throw new IllegalArgumentException("Date of birth cannot be in the future.");
            }

            String phoneText = phone.getText().strip();
            String emergencyMobileText = emergencyMobile.getText().strip();
            String zipText = zip.getText().strip();

            employee.setDOB(dob);
            employee.setPhone(phoneText.isEmpty()
                    ? "" : requireFormattedPhone(phoneText, "Phone"));
            employee.setEmergencyContactName(emergencyName.getText().strip());
            employee.setEmergencyContactMobile(emergencyMobileText.isEmpty()
                    ? "" : requireFormattedPhone(emergencyMobileText, "Emergency contact mobile"));
            employee.setStreetAddress(street.getText().strip());
            employee.setCity(city.getText().strip());
            employee.setState(state.getText().strip());
            employee.setZip(zipText.isEmpty() ? "" : requireValidZip(zipText));

            // Index 0 is "unassigned", which maps to a null division ID
            Integer selectedDivisionId = divisionBox.getSelectedIndex() >= 0
                    ? divisionIds.get(divisionBox.getSelectedIndex())
                    : null;

            // Save in the background and return to the details screen on success
            runRequest(
                    save,
                    () -> new EmployeeDAO().updateEmployee(employee, selectedDivisionId),
                    updated -> {
                        if (updated) {
                            showInfo("Employee information updated successfully.");
                            navigator.showScreen(new EmployeeDetailsScreen(
                                    navigator, employee, false, Map.of(), session));
                        } else {
                            showError("The employee record could not be updated.");
                        }
                    },
                    "The employee information could not be saved.",
                    cancel);
        } catch (DateTimeParseException e) {
            // Friendly messages for bad input
            showError("Enter dates in YYYY-MM-DD format.");
        } catch (NumberFormatException e) {
            showError("Enter a valid numeric salary.");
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
