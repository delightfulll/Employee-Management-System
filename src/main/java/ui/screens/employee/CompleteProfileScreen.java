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

public final class CompleteProfileScreen extends AbstractFormScreen {
    private final AccountSession session;
    private final Employee employee;
    private final boolean returnToDetails;

    private JTextField birthDate;
    private JTextField phone;
    private JTextField emergencyName;
    private JTextField emergencyMobile;
    private JTextField street;
    private JTextField city;
    private JTextField state;
    private JTextField zip;

    private JButton save;
    private JButton cancel;

    public CompleteProfileScreen(
            ScreenNavigator navigator,
            AccountSession session,
            Employee employee) {
        this(navigator, session, employee, false);
    }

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

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    @Override
    public String title() {
        return returnToDetails ? "Update my personal information" : "Complete your personal information";
    }

    @Override
    protected JPanel buildFormBody() {
        birthDate = new JTextField(
                employee.getDOB() == null ? "" : employee.getDOB().toString(), 22);
        phone = UiTheme.createPhoneField(valueOrEmpty(employee.getPhone()));
        emergencyName = new JTextField(valueOrEmpty(employee.getEmergencyContactName()), 22);
        emergencyMobile = UiTheme.createPhoneField(valueOrEmpty(employee.getEmergencyContactMobile()));
        street = new JTextField(valueOrEmpty(employee.getStreetAddress()), 22);
        city = new JTextField(valueOrEmpty(employee.getCity()), 22);
        state = new JTextField(valueOrEmpty(employee.getState()), 22);
        zip = UiTheme.createZipField(valueOrEmpty(employee.getZip()));

        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 6));
        UiTheme.addField(fields, "Date of birth (YYYY-MM-DD)", birthDate);
        UiTheme.addField(fields, "Phone (XXX-XXX-XXXX)", phone);
        UiTheme.addField(fields, "Emergency contact name", emergencyName);
        UiTheme.addField(fields, "Emergency contact mobile (XXX-XXX-XXXX)", emergencyMobile);
        UiTheme.addField(fields, "Street address", street);
        UiTheme.addField(fields, "City", city);
        UiTheme.addField(fields, "State abbreviation", state);
        UiTheme.addField(fields, "ZIP code (5 digits)", zip);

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

    @Override
    protected JPanel buildActionBar() {
        save = UiTheme.createButton("Save & continue");
        save.addActionListener(event -> submit());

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

    private void submit() {
        try {
            LocalDate dob = LocalDate.parse(required(birthDate, "Date of birth"));
            if (dob.isAfter(LocalDate.now())) {
                throw new IllegalArgumentException("Date of birth cannot be in the future.");
            }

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

            runRequest(
                    save,
                    () -> {
                        EmployeeDAO dao = new EmployeeDAO();
                        dao.updatePersonalDetails(employee);
                        return dao.getEmployeeForEdit(employee.getEmpID());
                    },
                    refreshed -> {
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
            showError("Enter date of birth in YYYY-MM-DD format.");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    @Override
    public JButton defaultButton() {
        return save;
    }
}
