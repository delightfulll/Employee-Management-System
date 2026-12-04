package ui.screens.employee;

import auth.AccountSession;
import dao.EmployeeDAO;
import model.Employee;
import ui.common.AbstractFormScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;
import ui.screens.session.SessionDashboardScreen;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

public final class AddEmployeeScreen extends AbstractFormScreen {
    private final AccountSession session;
    private final Map<Integer, String> jobTitles;

    private JTextField first;
    private JTextField last;
    private JTextField email;
    private JTextField hireDate;
    private JTextField salary;
    private JTextField birthDate;
    private JTextField ssn;
    private JComboBox<String> titles;
    private List<Integer> titleIds;
    private JButton save;
    private JButton back;

    public AddEmployeeScreen(
            ScreenNavigator navigator,
            AccountSession session,
            Map<Integer, String> jobTitles) {
        super(navigator);
        this.session = session;
        this.jobTitles = jobTitles;
    }

    @Override
    public String title() {
        return "Add an employee";
    }

    @Override
    protected JPanel buildFormBody() {
        first = new JTextField(22);
        last = new JTextField(22);
        email = new JTextField(22);
        hireDate = new JTextField(22);
        salary = new JTextField(22);
        birthDate = new JTextField(22);
        ssn = new JTextField(22);

        titles = new JComboBox<>();
        titleIds = List.copyOf(jobTitles.keySet());
        titleIds.forEach(id -> titles.addItem(id + " - " + jobTitles.get(id)));

        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 6));
        UiTheme.addField(fields, "First name", first);
        UiTheme.addField(fields, "Last name", last);
        UiTheme.addField(fields, "Email", email);
        UiTheme.addField(fields, "Hire date (YYYY-MM-DD)", hireDate);
        UiTheme.addField(fields, "Salary", salary);
        UiTheme.addField(fields, "Date of birth (YYYY-MM-DD)", birthDate);
        UiTheme.addField(fields, "SSN", ssn);
        UiTheme.addField(fields, "Job title", titles);
        return fields;
    }

    @Override
    protected JPanel buildActionBar() {
        save = UiTheme.createButton("Save employee");
        back = UiTheme.smallNavigationButton(
                "Cancel",
                "←",
                () -> navigator.showScreen(new SessionDashboardScreen(navigator, session)));

        save.addActionListener(event -> submit());
        return UiTheme.actions(save, back);
    }

    private void submit() {
        if (jobTitles.isEmpty()) {
            showError("Add a job title to the database before adding an employee.");
            return;
        }

        try {
            LocalDate hire = LocalDate.parse(required(hireDate, "Hire date"));
            LocalDate dob = LocalDate.parse(required(birthDate, "Date of birth"));

            if (dob.isAfter(LocalDate.now()) || dob.isAfter(hire)) {
                throw new IllegalArgumentException(
                        "Date of birth cannot be after today or the hire date.");
            }

            BigDecimal pay = new BigDecimal(required(salary, "Salary"));
            if (pay.signum() < 0) {
                throw new IllegalArgumentException("Salary must be zero or greater.");
            }

            String socialSecurity = ssn.getText().strip();
            if (!socialSecurity.matches("[0-9]{9}|[0-9]{3}-[0-9]{2}-[0-9]{4}")) {
                throw new IllegalArgumentException("Enter a 9-digit SSN.");
            }

            Employee employee = new Employee(
                    0,
                    required(first, "First name"),
                    required(last, "Last name"),
                    required(email, "Email"),
                    hire,
                    pay,
                    socialSecurity);

            int titleId = titleIds.get(titles.getSelectedIndex());

            runRequest(
                    save,
                    () -> new EmployeeDAO().addEmployee(employee, dob, titleId),
                    id -> {
                        showInfo("Employee added. Employee ID: " + id
                                + "\nThey can now create their account from the Employee menu.");
                        navigator.showScreen(new SessionDashboardScreen(navigator, session));
                    },
                    "The database could not save the employee.",
                    back);
        } catch (DateTimeParseException e) {
            showError("Enter dates in YYYY-MM-DD format.");
        } catch (NumberFormatException e) {
            showError("Enter a numeric salary.");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    @Override
    public JButton defaultButton() {
        return save;
    }
}
