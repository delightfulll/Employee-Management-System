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

public final class AddEmployeeScreen extends AbstractFormScreen {
    private final AccountSession session;
    private final Map<Integer, String> jobTitles;
    private final Map<Integer, String> divisions;

    private JTextField first;
    private JTextField last;
    private JTextField email;
    private JTextField hireDate;
    private JTextField salary;
    private JTextField birthDate;
    private JTextField ssn;
    private JComboBox<String> titles;
    private JComboBox<String> divisionBox;
    private List<Integer> titleIds;
    private List<Integer> divisionIds;
    private JButton save;
    private JButton back;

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
        ssn = UiTheme.createSsnField();

        titles = UiTheme.createComboBox();
        titleIds = List.copyOf(jobTitles.keySet());
        titleIds.forEach(id -> titles.addItem(id + " - " + jobTitles.get(id)));
        titles.setPreferredSize(new Dimension(
                first.getPreferredSize().width,
                Math.max(first.getPreferredSize().height, 30)));

        divisionBox = UiTheme.createComboBox();
        divisionIds = List.copyOf(divisions.keySet());
        divisionIds.forEach(id -> divisionBox.addItem(divisions.get(id)));
        divisionBox.setPreferredSize(new Dimension(
                first.getPreferredSize().width,
                Math.max(first.getPreferredSize().height, 30)));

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

    private static void addAlignedRow(JPanel panel, int row, String text, JComponent field) {
        JLabel label = new JLabel(text);
        label.setLabelFor(field);

        GridBagConstraints labelGbc = new GridBagConstraints();
        labelGbc.gridx = 0;
        labelGbc.gridy = row;
        labelGbc.anchor = GridBagConstraints.WEST;
        labelGbc.insets = new Insets(4, 0, 4, 16);
        panel.add(label, labelGbc);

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

            String socialSecurity = requireFormattedSsn(ssn.getText());

            Employee employee = new Employee(
                    0,
                    required(first, "First name"),
                    required(last, "Last name"),
                    required(email, "Email"),
                    hire,
                    pay,
                    socialSecurity);

            int titleId = titleIds.get(titles.getSelectedIndex());
            Integer divisionId = divisionIds.isEmpty() || divisionBox.getSelectedIndex() < 0
                    ? null
                    : divisionIds.get(divisionBox.getSelectedIndex());

            runRequest(
                    save,
                    () -> new EmployeeDAO().findPossibleDuplicates(
                            employee.getEmail(), employee.getSSN()),
                    matches -> {
                        if (matches.isEmpty() || confirmDuplicate(matches)) {
                            // runs after this request has re-enabled its buttons
                            SwingUtilities.invokeLater(
                                    () -> saveEmployee(employee, dob, titleId, divisionId));
                        }
                    },
                    "The database could not check for existing employees.",
                    back);
        } catch (DateTimeParseException e) {
            showError("Enter dates in YYYY-MM-DD format.");
        } catch (NumberFormatException e) {
            showError("Enter a numeric salary.");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    private boolean confirmDuplicate(List<String> matches) {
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

    private void saveEmployee(Employee employee, LocalDate dob, int titleId, Integer divisionId) {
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
    public JButton defaultButton() {
        return save;
    }
}