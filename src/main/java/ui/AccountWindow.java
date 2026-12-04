
package ui;

import auth.AccountService;
import auth.AccountSession;
import auth.AccountSession.Role;
import dao.EmployeeDAO;
import model.Employee;
import reports.MySqlReportRepository;
import reports.ReportRepository;

import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public final class AccountWindow extends JFrame {
    private final AccountService accounts = new AccountService();

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AccountWindow(false).setVisible(true));
    }

    public static void launchMain() {
        SwingUtilities.invokeLater(() -> new AccountWindow(true).setVisible(true));
    }

    private AccountWindow(boolean mainApplication) {
        super(mainApplication ? "Employee Management System" : "Company Z | Account Management");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        if (mainApplication) {
            showWelcome();
        } else {
            showManagementSignIn();
        }

        setLocationRelativeTo(null);
    }

    private void showWelcome() {
        JButton hr = navigationButton("HR administrator", () -> showRoleMenu(Role.HR_ADMIN));
        JButton employee = navigationButton("Employee", () -> showRoleMenu(Role.EMPLOYEE));

        showPanel("Welcome to the Employee Management System", actions(hr, employee), hr);
    }

    private void showRoleMenu(Role role) {
        JButton login = navigationButton("Log in", () -> showRoleSignIn(role, ""));

        JButton create = navigationButton("Create account", () -> {
            if (accounts.testRegistrationEnabled()) {
                showCreateAccount(null, role);
            } else {
                showError("Account creation from this menu is available in test mode. Contact HR for an account.");
            }
        });

        String title = role == Role.HR_ADMIN ? "HR administrator" : "Employee";

        showPanel(title, actions(login, create, navigationButton("Back", this::showWelcome)), login);
    }

    private void showRoleSignIn(Role role, String username) {
        showSignIn("Log in", username, role, () -> showRoleMenu(role), this::showSession);
    }

    private void showManagementSignIn() {
        showSignIn("Sign in to manage accounts", "", Role.HR_ADMIN, null, this::showAccountMenu);
    }

    private void showSignIn(String title, String initialUsername, Role role, Runnable goBack,
            Consumer<AccountSession> onSuccess) {
        JTextField username = new JTextField(initialUsername, 22);
        JPasswordField password = new JPasswordField(22);

        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 6));
        addField(fields, "Username", username);
        addField(fields, "Password", password);

        JButton signIn = new JButton("Sign in");

        JButton back = navigationButton("Back", () -> {
            password.setText("");
            goBack.run();
        });

        signIn.addActionListener(event -> {
            String name = username.getText();
            char[] secret = takePassword(password);

            runRequest(signIn, () -> {
                try {
                    return accounts.authenticate(name, secret)
                            .filter(session -> session.role() == role)
                            .orElse(null);
                } finally {
                    Arrays.fill(secret, '\0');
                }
            }, session -> {
                if (session == null) {
                    showError("Invalid username or password for the selected role.");
                    password.requestFocusInWindow();
                } else {
                    onSuccess.accept(session);
                }
            }, "Sign-in is unavailable. Check database connectivity and account setup.", back);
        });

        showForm(title, fields, signIn,
                goBack == null ? actions(signIn) : actions(signIn, back));

        (initialUsername.isEmpty() ? username : password).requestFocusInWindow();
    }

    private void showAccountMenu(AccountSession session) {
        JButton create = new JButton("Create account");
        create.addActionListener(event -> showCreateAccount(session, null));

        JButton logout = new JButton("Log out");
        logout.addActionListener(event -> showManagementSignIn());

        JPanel buttons = new JPanel();
        buttons.add(create);
        buttons.add(logout);

        showPanel("Signed in as " + session.username(), buttons, create);
    }

    private void showCreateAccount(AccountSession session, Role fixedRole) {
        Runnable goBack = fixedRole == null
                ? () -> showAccountMenu(session)
                : () -> showRoleMenu(fixedRole);

        JTextField username = new JTextField(22);
        JComboBox<Role> role = new JComboBox<>(new Role[] { Role.EMPLOYEE, Role.HR_ADMIN });
        JTextField employeeId = new JTextField(22);
        JPasswordField password = new JPasswordField(22);
        JPasswordField confirmation = new JPasswordField(22);

        role.addActionListener(event -> employeeId.setEnabled(role.getSelectedItem() == Role.EMPLOYEE));

        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 6));

        addField(fields, "Username", username);

        if (fixedRole == null) {
            addField(fields, "Role", role);
        }

        if (fixedRole != Role.HR_ADMIN) {
            addField(fields, "Existing employee ID", employeeId);
        }

        addField(fields, "Password (15–128 characters)", password);
        addField(fields, "Confirm password", confirmation);

        JButton create = new JButton("Create account");
        JButton cancel = new JButton("Cancel");

        cancel.addActionListener(event -> {
            password.setText("");
            confirmation.setText("");
            goBack.run();
        });

        create.addActionListener(event -> {
            Role selectedRole = fixedRole == null
                    ? (Role) role.getSelectedItem()
                    : fixedRole;

            Integer id = null;

            if (selectedRole == Role.EMPLOYEE) {
                try {
                    id = Integer.valueOf(employeeId.getText().strip());
                } catch (NumberFormatException e) {
                    showError("Enter a valid employee ID.");
                    return;
                }
            }

            Integer linkedId = id;
            String name = username.getText();

            char[] secret = takePassword(password);
            char[] repeated = takePassword(confirmation);

            boolean matches = Arrays.equals(secret, repeated);
            Arrays.fill(repeated, '\0');

            if (!matches) {
                Arrays.fill(secret, '\0');
                showError("Passwords did not match.");
                return;
            }

            cancel.setEnabled(false);

            runRequest(create, () -> {
                try {
                    if (fixedRole == null) {
                        accounts.createAccount(session, name, selectedRole, linkedId, secret);
                    } else {
                        accounts.registerTestAccount(name, selectedRole, linkedId, secret);
                    }

                    return name.strip();
                } finally {
                    Arrays.fill(secret, '\0');
                }
            }, created -> {
                JOptionPane.showMessageDialog(this, "Account created for " + created + ".");

                if (fixedRole == null) {
                    showAccountMenu(session);
                } else {
                    showRoleSignIn(fixedRole, created);
                }
            }, "Account creation failed. Check database permissions, username, and employee ID.", cancel);
        });

        showForm("Create an account", fields, create, actions(create, cancel));
        username.requestFocusInWindow();
    }

    private void showSession(AccountSession session) {
        JButton reports = navigationButton("Reports", () -> showReports(session));
        JButton logout = navigationButton("Log out", this::showWelcome);

        JPanel buttons = actions(reports);

        if (session.role() == Role.HR_ADMIN) {
            JButton add = new JButton("Add an employee");
            JButton search = navigationButton("Search employees", () -> showEmployeeSearch(session));

            buttons.add(add);
            buttons.add(search);

            add.addActionListener(event -> runRequest(add, new EmployeeDAO()::getJobTitles,
                    titles -> showAddEmployee(session, titles),
                    "The database could not load job titles.", reports, search, logout));
        } else {
            JButton myInformation = navigationButton(
                    "My information", () -> showMyInformation(session));

            buttons.add(myInformation);
        }

        buttons.add(logout);

        showPanel("Signed in as " + session.username(), buttons, reports);
    }

    private void showEmployeeSearch(AccountSession session) {
        JComboBox<String> searchType = new JComboBox<>(
                new String[] { "Employee ID", "Name", "Date of birth", "SSN" });

        JTextField firstValue = new JTextField(22);
        JTextField secondValue = new JTextField(22);

        JLabel firstLabel = new JLabel("Employee ID");
        JLabel secondLabel = new JLabel("Last name");

        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 6));

        addField(fields, "Search by", searchType);
        addField(fields, firstLabel, firstValue);
        addField(fields, secondLabel, secondValue);

        secondLabel.setVisible(false);
        secondValue.setVisible(false);

        searchType.addActionListener(event -> {
            String selected = (String) searchType.getSelectedItem();

            firstLabel.setText(switch (selected) {
                case "Employee ID" -> "Employee ID";
                case "Name" -> "First name";
                case "Date of birth" -> "Date of birth (YYYY-MM-DD)";
                case "SSN" -> "SSN";
                default -> "Search value";
            });

            boolean nameSearch = "Name".equals(selected);

            secondLabel.setVisible(nameSearch);
            secondValue.setVisible(nameSearch);

            pack();
        });

        JButton search = new JButton("Search");
        JButton back = navigationButton("Back", () -> showSession(session));

        search.addActionListener(event -> {
            String selected = (String) searchType.getSelectedItem();
            String value = firstValue.getText().strip();

            EmployeeDAO dao = new EmployeeDAO();

            if (value.isEmpty()) {
                showError("Enter a search value.");
                return;
            }

            Callable<Employee> request;

            try {
                switch (selected) {
                    case "Employee ID" -> {
                        int id = Integer.parseInt(value);
                        request = () -> dao.getEmployeeByID(id);
                    }

                    case "Name" -> {
                        String lastName = secondValue.getText().strip();

                        if (lastName.isEmpty()) {
                            showError("Enter the employee's last name.");
                            return;
                        }

                        request = () -> dao.searchEmployeeByName(value, lastName);
                    }

                    case "Date of birth" -> {
                        LocalDate dob = LocalDate.parse(value);
                        request = () -> dao.searchEmployeeByDOB(dob);
                    }

                    case "SSN" -> {
                        if (!value.matches("[0-9]{9}|[0-9]{3}-[0-9]{2}-[0-9]{4}")) {
                            showError("Enter a valid 9-digit SSN.");
                            return;
                        }

                        request = () -> dao.searchEmployeeBySSN(value);
                    }

                    default -> {
                        showError("Select a valid search type.");
                        return;
                    }
                }
            } catch (NumberFormatException e) {
                showError("Enter a valid numeric employee ID.");
                return;
            } catch (DateTimeParseException e) {
                showError("Enter the date of birth in YYYY-MM-DD format.");
                return;
            }

            runRequest(search, request, employee -> {
                if (employee == null) {
                    showError("No matching employee was found.");
                } else {
                    showEmployeeDetails(employee, false);
                }
            }, "The database could not search for the employee.", back);
        });

        showForm("Search employees", fields, search, actions(search, back));
    }

    private void showMyInformation(AccountSession session) {
        Integer employeeId = session.employeeId();

        if (employeeId == null || employeeId <= 0) {
            showError("Your account is not linked to a valid employee record.");
            return;
        }

        JButton load = new JButton("Load my information");
        JButton back = navigationButton("Back", () -> showSession(session));

        Runnable loadAction = () -> runRequest(load,
                () -> {
                    EmployeeDAO dao = new EmployeeDAO();
                    Employee employee = dao.getEmployeeByID(employeeId);
                    if (employee == null) {
                        return null;
                    }
                    Map<String, String> demographics = dao.getDemographicData(employeeId);
                    return Map.entry(employee, demographics);
                },
                entry -> {
                    if (entry == null) {
                        showError("Your employee record could not be found.");
                    } else {
                        showEmployeeDetails(entry.getKey(), true, entry.getValue());
                    }
                },
                "Your employee information could not be loaded.",
                back);

        load.addActionListener(event -> loadAction.run());

        showForm("My employee information",
                new JPanel(new BorderLayout()),
                load,
                actions(load, back));

        loadAction.run();
    }

    private void showEmployeeDetails(Employee employee, boolean ownRecord) {
        showEmployeeDetails(employee, ownRecord, Map.of());
    }

    private void showEmployeeDetails(Employee employee, boolean ownRecord, Map<String, String> demographics) {
        StringBuilder details = new StringBuilder("""
                Employee ID: %d
                Name: %s %s
                Email: %s
                Hire date: %s
                Salary: %s
                """.formatted(
                employee.getEmpID(),
                employee.getFname(),
                employee.getLname(),
                employee.getEmail(),
                employee.getHireDate(),
                employee.getSalary()));

        if (ownRecord) {
            details.append("SSN: ").append(employee.getSSN()).append("\n\n");
            details.append("--- Demographic Information ---\n");
            if (demographics == null || demographics.isEmpty()) {
                details.append("No demographic record on file.\n");
            } else {
                demographics.forEach((column, value) -> details.append(column).append(": ").append(value).append("\n"));
            }
        }

        JTextArea output = new JTextArea(details.toString(), ownRecord ? 14 : 8, ownRecord ? 42 : 35);
        output.setEditable(false);
        output.setCaretPosition(0);

        String title = ownRecord ? "My employee information" : "Employee details";

        JOptionPane.showMessageDialog(
                this,
                new JScrollPane(output),
                title,
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void showReports(AccountSession session) {
        ReportRepository reports = new MySqlReportRepository();

        boolean hr = session.role() == Role.HR_ADMIN;

        JComboBox<String> report = new JComboBox<>();
        report.addItem("New hires");

        if (hr) {
            report.addItem("Monthly gross pay by job title");
            report.addItem("Monthly gross pay by division");
            report.addItem("Employees grouped by job title");
        } else {
            report.addItem("My pay statement history");
        }

        JTextField start = new JTextField(16);
        JTextField end = new JTextField(16);
        JTextField month = new JTextField(16);

        JPanel dates = new JPanel(new BorderLayout());

        JPanel rangeFields = new JPanel(new GridLayout(0, 1, 0, 6));
        addField(rangeFields, "Start date (YYYY-MM-DD)", start);
        addField(rangeFields, "End date (YYYY-MM-DD)", end);

        JPanel monthFields = new JPanel(new GridLayout(0, 1, 0, 6));
        addField(monthFields, "Month (YYYY-MM)", month);

        dates.add(rangeFields, BorderLayout.NORTH);
        dates.add(monthFields, BorderLayout.SOUTH);

        monthFields.setVisible(false);

        report.addActionListener(event -> {
            int index = report.getSelectedIndex();

            rangeFields.setVisible(index == 0);
            monthFields.setVisible(hr && (index == 1 || index == 2));

            pack();
        });

        JButton run = new JButton("Run report");
        JButton back = navigationButton("Back", () -> showSession(session));

        run.addActionListener(event -> {
            int index = report.getSelectedIndex();
            String title = (String) report.getSelectedItem();

            Callable<String> request;

            try {
                if (index == 0) {
                    LocalDate from = LocalDate.parse(start.getText().strip());
                    LocalDate to = LocalDate.parse(end.getText().strip());

                    if (to.isBefore(from)) {
                        showError("The end date must be on or after the start date.");
                        return;
                    }

                    request = () -> reportText("Hire date | Employee",
                            reports.newHires(from, to).stream()
                                    .map(row -> row.hireDate() + " | "
                                            + row.firstName() + " " + row.lastName())
                                    .toList());

                } else if (!hr) {
                    request = () -> reportText(
                            "Pay date | Gross pay | Federal tax | Medicare | Social Security | State tax | 401(k) | Health care",
                            reports.payHistory(session.employeeId()).stream()
                                    .map(row -> "%s | %s | %s | %s | %s | %s | %s | %s".formatted(
                                            row.date(), row.earnings(), row.federalTax(), row.medicare(),
                                            row.socialSecurity(), row.stateTax(), row.retirement(), row.healthCare()))
                                    .toList());

                } else if (index == 3) {
                    request = () -> reportText("Job title | Employee | ID",
                            reports.employeesByTitle().stream()
                                    .map(row -> "%s | %s %s | %d".formatted(
                                            row.title(), row.firstName(), row.lastName(), row.employeeId()))
                                    .toList());

                } else {
                    YearMonth period = YearMonth.parse(month.getText().strip());

                    request = () -> {
                        var totals = index == 1
                                ? reports.monthlyPayByTitle(period)
                                : reports.monthlyPayByDivision(period);

                        return reportText(
                                index == 1 ? "Job title | Gross pay" : "Division | Gross pay",
                                totals.stream()
                                        .map(row -> row.group() + " | " + row.grossPay())
                                        .toList());
                    };
                }

            } catch (DateTimeParseException e) {
                showError("Enter a valid date in the requested format.");
                return;
            }

            runRequest(run, request, result -> {
                JTextArea output = new JTextArea(result, 16, 72);
                output.setEditable(false);
                output.setCaretPosition(0);

                JOptionPane.showMessageDialog(
                        this,
                        new JScrollPane(output),
                        title,
                        JOptionPane.PLAIN_MESSAGE);
            }, "The database could not load the report.", back);
        });

        JPanel fields = new JPanel(new BorderLayout(0, 6));
        fields.add(report, BorderLayout.NORTH);
        fields.add(dates, BorderLayout.CENTER);

        showForm("Reports", fields, run, actions(run, back));
    }

    private static String reportText(String header, List<String> rows) {
        return rows.isEmpty()
                ? "No matching records."
                : header + "\n" + String.join("\n", rows);
    }

    private void showAddEmployee(AccountSession session, Map<Integer, String> jobTitles) {
        if (jobTitles.isEmpty()) {
            showError("Add a job title to the database before adding an employee.");
            return;
        }

        JTextField first = new JTextField(22);
        JTextField last = new JTextField(22);
        JTextField email = new JTextField(22);
        JTextField hireDate = new JTextField(22);
        JTextField salary = new JTextField(22);
        JTextField birthDate = new JTextField(22);
        JTextField ssn = new JTextField(22);

        JComboBox<String> titles = new JComboBox<>();

        List<Integer> titleIds = List.copyOf(jobTitles.keySet());

        titleIds.forEach(id -> titles.addItem(id + " - " + jobTitles.get(id)));

        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 6));

        addField(fields, "First name", first);
        addField(fields, "Last name", last);
        addField(fields, "Email", email);
        addField(fields, "Hire date (YYYY-MM-DD)", hireDate);
        addField(fields, "Salary", salary);
        addField(fields, "Date of birth (YYYY-MM-DD)", birthDate);
        addField(fields, "SSN", ssn);
        addField(fields, "Job title", titles);

        JButton save = new JButton("Save employee");
        JButton back = navigationButton("Cancel", () -> showSession(session));

        save.addActionListener(event -> {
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

                runRequest(save,
                        () -> new EmployeeDAO().addEmployee(employee, dob, titleId),
                        id -> {
                            JOptionPane.showMessageDialog(
                                    this,
                                    "Employee added. Employee ID: " + id);
                            showSession(session);
                        },
                        "The database could not save the employee. Your answers are still available.",
                        back);

            } catch (DateTimeParseException e) {
                showError("Enter dates in YYYY-MM-DD format.");
            } catch (NumberFormatException e) {
                showError("Enter a numeric salary.");
            } catch (IllegalArgumentException e) {
                showError(e.getMessage());
            }
        });

        showForm("Add an employee", fields, save, actions(save, back));
    }

    private static String required(JTextField field, String label) {
        String value = field.getText().strip();

        if (value.isEmpty()) {
            throw new IllegalArgumentException(label + " is required.");
        }

        return value;
    }

    private void showForm(String title, JPanel fields, JButton defaultButton, JPanel buttons) {
        JPanel form = new JPanel(new BorderLayout(0, 12));

        form.add(fields, BorderLayout.CENTER);
        form.add(buttons, BorderLayout.SOUTH);

        showPanel(title, form, defaultButton);
    }

    private static JButton navigationButton(String label, Runnable action) {
        JButton button = new JButton(label);
        button.addActionListener(event -> action.run());
        return button;
    }

    private static JPanel actions(JButton... buttons) {
        JPanel panel = new JPanel();

        for (JButton button : buttons) {
            panel.add(button);
        }

        return panel;
    }

    private void showPanel(String title, JPanel body, JButton defaultButton) {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JLabel heading = new JLabel(title);
        heading.setFont(heading.getFont().deriveFont(java.awt.Font.BOLD, 18f));

        panel.add(heading, BorderLayout.NORTH);
        panel.add(body, BorderLayout.CENTER);

        if (defaultButton.getParent() == null) {
            panel.add(defaultButton, BorderLayout.SOUTH);
        }

        setContentPane(panel);
        getRootPane().setDefaultButton(defaultButton);

        pack();
    }

    private static void addField(JPanel panel, String text, JComponent field) {
        JLabel label = new JLabel(text);
        label.setLabelFor(field);

        panel.add(label);
        panel.add(field);
    }

    private static void addField(JPanel panel, JLabel label, JComponent field) {
        label.setLabelFor(field);

        panel.add(label);
        panel.add(field);
    }

    private static char[] takePassword(JPasswordField field) {
        char[] password = field.getPassword();
        field.setText("");

        return password;
    }

    private <T> void runRequest(JButton button, Callable<T> request, Consumer<T> success,
            String error, JButton... otherButtons) {
        button.setEnabled(false);

        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return request.call();
            }

            @Override
            protected void done() {
                try {
                    success.accept(get());

                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();

                    showError(cause instanceof IllegalArgumentException
                            ? cause.getMessage()
                            : error);

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError(error);

                } finally {
                    button.setEnabled(true);

                    for (JButton other : otherButtons) {
                        other.setEnabled(true);
                    }
                }
            }
        }.execute();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "Account Management",
                JOptionPane.ERROR_MESSAGE);
    }
}