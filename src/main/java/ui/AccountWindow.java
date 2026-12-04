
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
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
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

    private static final Color BACKGROUND = new Color(245, 247, 250);
    private static final Color FOREGROUND = new Color(35, 48, 68);
    private static final Color ACCENT = new Color(48, 72, 110);
    private static final Color WHITE = Color.WHITE;
    private static final Color BORDER = new Color(225, 230, 237);

    private static final Font REGULAR_FONT = new Font("Avenir Next", Font.PLAIN, 14);
    private static final Font BOLD_FONT = new Font("Avenir Next", Font.BOLD, 14);

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AccountWindow(false).setVisible(true));
    }

    public static void launchMain() {
        SwingUtilities.invokeLater(() -> new AccountWindow(true).setVisible(true));
    }

    private AccountWindow(boolean mainApplication) {
        super(mainApplication
                ? "Employee Management System"
                : "Company Z | Account Management");

        applyTheme();

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(650, 450));

        if (mainApplication) {
            showWelcome();
        } else {
            showManagementSignIn();
        }

        setLocationRelativeTo(null);
    }

    private static void applyTheme() {
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("OptionPane.background", BACKGROUND);
        UIManager.put("OptionPane.messageForeground", FOREGROUND);
        UIManager.put("OptionPane.messageFont", REGULAR_FONT);

        UIManager.put("Label.foreground", FOREGROUND);
        UIManager.put("Label.font", REGULAR_FONT);

        UIManager.put("Button.font", BOLD_FONT);
        UIManager.put("Button.background", ACCENT);
        UIManager.put("Button.foreground", WHITE);
        UIManager.put("Button.focus", BACKGROUND);
        UIManager.put("Button.margin", new java.awt.Insets(9, 16, 9, 16));

        UIManager.put("TextField.font", REGULAR_FONT);
        UIManager.put("TextField.background", WHITE);
        UIManager.put("TextField.foreground", FOREGROUND);
        UIManager.put("TextField.caretForeground", ACCENT);

        UIManager.put("PasswordField.font", REGULAR_FONT);
        UIManager.put("PasswordField.background", WHITE);
        UIManager.put("PasswordField.foreground", FOREGROUND);

        UIManager.put("ComboBox.font", REGULAR_FONT);
        UIManager.put("ComboBox.background", WHITE);
        UIManager.put("ComboBox.foreground", FOREGROUND);
        

        UIManager.put("TextArea.font", REGULAR_FONT);
        UIManager.put("TextArea.background", WHITE);
        UIManager.put("TextArea.foreground", FOREGROUND);

        UIManager.put("ScrollPane.background", WHITE);
        UIManager.put("Viewport.background", WHITE);
    }

    private static JButton createButton(String text) {
        return new RoundedButton(text);
    }

    private static final class RoundedButton extends JButton {
        private static final int ARC = 18;

        private RoundedButton(String text) {
            super(text);

            setFont(BOLD_FONT);
            setForeground(WHITE);
            setBackground(ACCENT);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(getBackground());
            g2.fillRoundRect(
                    0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC);

            g2.dispose();

            super.paintComponent(graphics);
        }
    }

    // Simple eye and eye-off icons for the SSN visibility toggle.
    private static final class EyeIcon implements Icon {
        private final boolean hidden;

        private EyeIcon(boolean hidden) {
            this.hidden = hidden;
        }

        @Override
        public int getIconWidth() {
            return 22;
        }

        @Override
        public int getIconHeight() {
            return 22;
        }

        @Override
        public void paintIcon(
                Component component,
                Graphics graphics,
                int x,
                int y) {

            Graphics2D g2 = (Graphics2D) graphics.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(ACCENT);
            g2.setStroke(new BasicStroke(
                    1.8f,
                    BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));

            Path2D eye = new Path2D.Double();
            eye.moveTo(x + 2, y + 11);
            eye.curveTo(
                    x + 6, y + 4,
                    x + 16, y + 4,
                    x + 20, y + 11);
            eye.curveTo(
                    x + 16, y + 18,
                    x + 6, y + 18,
                    x + 2, y + 11);

            g2.draw(eye);

            if (!hidden) {
                g2.fill(new Ellipse2D.Double(
                        x + 8, y + 8, 6, 6));
            } else {
                g2.draw(new Line2D.Double(
                        x + 3, y + 19,
                        x + 19, y + 3));
            }

            g2.dispose();
        }
    }

    private void showWelcome() {
        JButton hr = navigationButton(
                "HR administrator",
                () -> showRoleMenu(Role.HR_ADMIN));

        JButton employee = navigationButton(
                "Employee",
                () -> showRoleMenu(Role.EMPLOYEE));

        showPanel(
                "Welcome to the Employee Management System",
                navigationOptions(hr, employee),
                hr);
    }

    private void showRoleMenu(Role role) {
        JButton login = navigationButton(
                "Log in",
                () -> showRoleSignIn(role, ""));

        JButton create = navigationButton(
                "Create account",
                () -> {
                    if (accounts.testRegistrationEnabled()) {
                        showCreateAccount(null, role);
                    } else {
                        showError(
                                "Account creation from this menu is available in test mode. Contact HR for an account.");
                    }
                });

        String title = role == Role.HR_ADMIN
                ? "HR administrator"
                : "Employee";

        JButton back = smallNavigationButton(
                "Back",
                "←",
                this::showWelcome);

        showPanel(
                title,
                navigationOptions(login, create, back),
                login);
    }

    private void showRoleSignIn(Role role, String username) {
        showSignIn(
                "Log in",
                username,
                role,
                () -> showRoleMenu(role),
                this::showSession);
    }

    private void showManagementSignIn() {
        showSignIn(
                "Sign in to manage accounts",
                "",
                Role.HR_ADMIN,
                null,
                this::showAccountMenu);
    }

    private void showSignIn(
            String title,
            String initialUsername,
            Role role,
            Runnable goBack,
            Consumer<AccountSession> onSuccess) {

        JTextField username = new JTextField(initialUsername, 22);
        JPasswordField password = new JPasswordField(22);

        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 6));
        addField(fields, "Username", username);
        addField(fields, "Password", password);

        JButton signIn = createButton("Sign in");

        JButton back = smallNavigationButton("Back", "←", () -> {
            password.setText("");

            if (goBack != null) {
                goBack.run();
            }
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

        showForm(
                title,
                fields,
                signIn,
                goBack == null ? actions(signIn) : actions(signIn, back));

        (initialUsername.isEmpty() ? username : password).requestFocusInWindow();
    }

    private void showAccountMenu(AccountSession session) {
        JButton create = navigationButton(
                "Create account",
                () -> showCreateAccount(session, null));

        JButton logout = smallNavigationButton(
                "Log out",
                "↪",
                this::showManagementSignIn);

        showPanel(
                "Signed in as " + session.username(),
                navigationOptions(create, logout),
                create);
    }

    private void showCreateAccount(AccountSession session, Role fixedRole) {
        Runnable goBack = fixedRole == null
                ? () -> showAccountMenu(session)
                : () -> showRoleMenu(fixedRole);

        JTextField username = new JTextField(22);
        JComboBox<Role> role = new JComboBox<>(
                new Role[] { Role.EMPLOYEE, Role.HR_ADMIN });
        JTextField employeeId = new JTextField(22);
        JPasswordField password = new JPasswordField(22);
        JPasswordField confirmation = new JPasswordField(22);

        role.addActionListener(event ->
                employeeId.setEnabled(role.getSelectedItem() == Role.EMPLOYEE));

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

        JButton create = createButton("Create account");
        JButton cancel = smallNavigationButton("Cancel", "←", () -> {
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
                        accounts.createAccount(
                                session, name, selectedRole, linkedId, secret);
                    } else {
                        accounts.registerTestAccount(
                                name, selectedRole, linkedId, secret);
                    }

                    return name.strip();
                } finally {
                    Arrays.fill(secret, '\0');
                }
            }, created -> {
                JOptionPane.showMessageDialog(
                        this,
                        "Account created for " + created + ".");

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
        JButton reports = navigationButton(
                "Reports",
                () -> showReports(session));

        JButton logout = smallNavigationButton(
                "Log out",
                "↪",
                this::showWelcome);

        JPanel buttons;

        if (session.role() == Role.HR_ADMIN) {
            JButton add = navigationButton(
                    "Add an employee",
                    () -> { });

            JButton search = navigationButton(
                    "Search employees",
                    () -> showEmployeeSearch(session));

            JButton salaryManagement = navigationButton(
                    "Manage salary increases",
                    () -> SalaryAdjustmentWindow.open(this, session));

            add.addActionListener(event ->
                    runRequest(
                            add,
                            new EmployeeDAO()::getJobTitles,
                            titles -> showAddEmployee(session, titles),
                            "The database could not load job titles.",
                            reports,
                            search,
                            logout));

            buttons = navigationOptions(
                    reports, add, search, salaryManagement, logout);
        } else {
            JButton myInformation = navigationButton(
                    "My information",
                    () -> showMyInformation(session));

            JButton search = navigationButton(
                    "Search employees",
                    () -> showEmployeeSearch(session));

            buttons = navigationOptions(
                    reports, myInformation, search, logout);
        }

        showPanel("Hello, " + session.username() + "!", buttons, reports);
    }

    private void showEmployeeSearch(AccountSession session) {
        String[] searchOptions = {
                "Employee ID", "Name", "Date of birth", "SSN"
        };

        JComboBox<String> searchType = new JComboBox<>(searchOptions);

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

        JButton search = createButton("Search");

        JButton back = smallNavigationButton(
                "Back",
                "←",
                () -> showSession(session));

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

            runRequest(
                    search,
                    request,
                    employee -> {
                        if (employee == null) {
                            showError("No matching employee was found.");
                        } else {
                            showEmployeeDetails(employee, false, session);
                        }
                    },
                    "The database could not search for the employee.",
                    back);
        });

        showForm("Search employees", fields, search, actions(search, back));
    }

    private void showMyInformation(AccountSession session) {
        Integer employeeId = session.employeeId();

        if (employeeId == null || employeeId <= 0) {
            showError("Your account is not linked to a valid employee record.");
            return;
        }

        JButton load = createButton("Load my information");

        JButton back = smallNavigationButton(
                "Back",
                "←",
                () -> showSession(session));

        Runnable loadAction = () -> runRequest(
                load,
                () -> {
                    EmployeeDAO dao = new EmployeeDAO();
                    Employee employee = dao.getEmployeeForEdit(employeeId);

                    if (employee == null) {
                        return null;
                    }

                    Map<String, String> demographics =
                            dao.getDemographicData(employeeId);

                    return Map.entry(employee, demographics);
                },
                entry -> {
                    if (entry == null) {
                        showError("Your employee record could not be found.");
                    } else {
                        displayEmployeeDetails(
                                entry.getKey(),
                                true,
                                entry.getValue(),
                                session);
                    }
                },
                "Your employee information could not be loaded.",
                back);

        load.addActionListener(event -> loadAction.run());

        showForm(
                "My employee information",
                new JPanel(new BorderLayout()),
                load,
                actions(load, back));

        loadAction.run();
    }

    private void showEmployeeDetails(
            Employee employee,
            boolean ownRecord,
            AccountSession session) {

        JButton load = createButton("Load employee");

        runRequest(
                load,
                () -> new EmployeeDAO().getEmployeeForEdit(employee.getEmpID()),
                fullEmployee -> {
                    if (fullEmployee == null) {
                        showError("The employee record could not be found.");
                        showEmployeeSearch(session);
                    } else {
                        displayEmployeeDetails(
                                fullEmployee,
                                ownRecord,
                                Map.of(),
                                session);
                    }
                },
                "The employee information could not be loaded.");
    }

    private void displayEmployeeDetails(
            Employee employee,
            boolean ownRecord,
            Map<String, String> demographics,
            AccountSession session) {

        boolean hrAdmin = session.role() == Role.HR_ADMIN;

        JTextArea output = new JTextArea(
                formatEmployeeDetails(employee), 20, 55);

        output.setEditable(false);
        output.setLineWrap(true);
        output.setWrapStyleWord(true);
        output.setCaretPosition(0);

        JPanel fields = new JPanel(new BorderLayout(0, 8));
        fields.add(new JScrollPane(output), BorderLayout.CENTER);

        JLabel ssnLabel = new JLabel(maskSSN(employee.getSSN()));

        JButton eyeButton = new JButton();
        eyeButton.setIcon(new EyeIcon(false));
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
                showError(
                        "You can only view your own full Social Security Number. "
                        + "Viewing other employees' SSNs is restricted to HR administrators.");
                return;
            }

            boolean currentlyMasked =
                    ssnLabel.getText().equals(maskSSN(employee.getSSN()));

            if (currentlyMasked) {
                ssnLabel.setText(displayValue(employee.getSSN()));
                eyeButton.setIcon(new EyeIcon(true));
                eyeButton.setToolTipText("Hide SSN");
            } else {
                ssnLabel.setText(maskSSN(employee.getSSN()));
                eyeButton.setIcon(new EyeIcon(false));
                eyeButton.setToolTipText("View SSN");
            }
        });

        JPanel ssnPanel = new JPanel(new BorderLayout(8, 0));
        ssnPanel.add(new JLabel("SSN:"), BorderLayout.WEST);
        ssnPanel.add(ssnLabel, BorderLayout.CENTER);
        ssnPanel.add(eyeButton, BorderLayout.EAST);

        fields.add(ssnPanel, BorderLayout.SOUTH);

        JButton back = smallNavigationButton("Back", "←", () -> {
            if (ownRecord) {
                showSession(session);
            } else {
                showEmployeeSearch(session);
            }
        });

        if (!hrAdmin) {
            showForm(
                    ownRecord ? "My employee information" : "Employee details",
                    fields,
                    back,
                    actions(back));
            return;
        }

        JButton edit = createButton("Edit employee");
        JButton delete = createButton("Delete employee");

        Dimension buttonSize = new Dimension(180, 45);

        edit.setPreferredSize(buttonSize);
        edit.setMinimumSize(buttonSize);
        edit.setMaximumSize(buttonSize);

        delete.setPreferredSize(buttonSize);
        delete.setMinimumSize(buttonSize);
        delete.setMaximumSize(buttonSize);

        edit.addActionListener(
                event -> showEditEmployee(employee, session));

        delete.addActionListener(
                event -> confirmDeleteEmployee(employee, session));

        showForm(
                "Employee details",
                fields,
                edit,
                actions(edit, delete, back));
    }

    private String formatEmployeeDetails(Employee employee) {
        return """
                EMPLOYEE INFORMATION

                Employee ID: %s
                First name: %s
                Last name: %s
                Email: %s
                Hire date: %s
                Salary: %s

                PERSONAL INFORMATION

                Date of birth: %s
                Phone: %s

                EMERGENCY CONTACT

                Contact name: %s
                Contact mobile: %s

                ADDRESS INFORMATION

                Street address: %s
                City: %s
                State: %s
                ZIP code: %s
                """.formatted(
                employee.getEmpID(),
                displayValue(employee.getFname()),
                displayValue(employee.getLname()),
                displayValue(employee.getEmail()),
                displayValue(employee.getHireDate()),
                displayValue(employee.getSalary()),
                displayValue(employee.getDOB()),
                displayValue(employee.getPhone()),
                displayValue(employee.getEmergencyContactName()),
                displayValue(employee.getEmergencyContactMobile()),
                displayValue(employee.getStreetAddress()),
                displayValue(employee.getCity()),
                displayValue(employee.getState()),
                displayValue(employee.getZip()));
    }

    private static String displayValue(Object value) {
        if (value == null || value.toString().isBlank()) {
            return "Not provided";
        }

        return value.toString();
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

    private void showEditEmployee(Employee original, AccountSession session) {
        JButton load = createButton("Load employee");

        runRequest(
                load,
                () -> new EmployeeDAO().getEmployeeForEdit(original.getEmpID()),
                employee -> {
                    if (employee == null) {
                        showError("The employee record could not be found.");
                        showEmployeeSearch(session);
                    } else {
                        buildEditEmployeeForm(employee, session);
                    }
                },
                "The employee information could not be loaded.");
    }

    private void buildEditEmployeeForm(Employee employee, AccountSession session) {
        JTextField first = new JTextField(employee.getFname(), 22);
        JTextField last = new JTextField(employee.getLname(), 22);
        JTextField email = new JTextField(employee.getEmail(), 22);

        JTextField hireDate = new JTextField(
                employee.getHireDate() == null
                        ? ""
                        : employee.getHireDate().toString(),
                22);

        JTextField salary = new JTextField(
                employee.getSalary() == null
                        ? ""
                        : employee.getSalary().toString(),
                22);

        JTextField ssn = new JTextField(valueOrEmpty(employee.getSSN()), 22);

        JTextField birthDate = new JTextField(
                employee.getDOB() == null
                        ? ""
                        : employee.getDOB().toString(),
                22);

        JTextField phone = new JTextField(valueOrEmpty(employee.getPhone()), 22);

        JTextField emergencyName = new JTextField(
                valueOrEmpty(employee.getEmergencyContactName()), 22);

        JTextField emergencyMobile = new JTextField(
                valueOrEmpty(employee.getEmergencyContactMobile()), 22);

        JTextField street = new JTextField(
                valueOrEmpty(employee.getStreetAddress()), 22);

        JTextField city = new JTextField(valueOrEmpty(employee.getCity()), 22);
        JTextField state = new JTextField(valueOrEmpty(employee.getState()), 22);
        JTextField zip = new JTextField(valueOrEmpty(employee.getZip()), 22);

        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 6));

        addField(fields, "First name", first);
        addField(fields, "Last name", last);
        addField(fields, "Email", email);
        addField(fields, "Hire date (YYYY-MM-DD)", hireDate);
        addField(fields, "Salary", salary);
        addField(fields, "SSN", ssn);

        addField(fields, "Date of birth (YYYY-MM-DD)", birthDate);
        addField(fields, "Phone", phone);
        addField(fields, "Emergency contact name", emergencyName);
        addField(fields, "Emergency contact mobile", emergencyMobile);

        addField(fields, "Street address", street);
        addField(fields, "City", city);
        addField(fields, "State abbreviation", state);
        addField(fields, "ZIP code", zip);

        JButton save = createButton("Save changes");

        JButton cancel = smallNavigationButton(
                "Cancel",
                "←",
                () -> showEmployeeDetails(employee, false, session));

        save.addActionListener(event -> {
            try {
                employee.setFname(required(first, "First name"));
                employee.setLname(required(last, "Last name"));
                employee.setEmail(required(email, "Email"));

                employee.setHireDate(
                        LocalDate.parse(required(hireDate, "Hire date")));

                BigDecimal pay = new BigDecimal(
                        required(salary, "Salary"));

                if (pay.signum() < 0) {
                    throw new IllegalArgumentException(
                            "Salary must be zero or greater.");
                }

                employee.setSalary(pay);

                String socialSecurity = required(ssn, "SSN");

                if (!socialSecurity.matches(
                        "[0-9]{9}|[0-9]{3}-[0-9]{2}-[0-9]{4}")) {
                    throw new IllegalArgumentException(
                            "Enter a valid 9-digit SSN.");
                }

                employee.setSSN(socialSecurity);

                String dobText = birthDate.getText().strip();
                LocalDate dob = dobText.isEmpty()
                        ? null
                        : LocalDate.parse(dobText);

                if (dob != null && dob.isAfter(LocalDate.now())) {
                    throw new IllegalArgumentException(
                            "Date of birth cannot be in the future.");
                }

                employee.setDOB(dob);
                employee.setPhone(phone.getText().strip());
                employee.setEmergencyContactName(
                        emergencyName.getText().strip());
                employee.setEmergencyContactMobile(
                        emergencyMobile.getText().strip());

                employee.setStreetAddress(street.getText().strip());
                employee.setCity(city.getText().strip());
                employee.setState(state.getText().strip());
                employee.setZip(zip.getText().strip());

                runRequest(
                        save,
                        () -> new EmployeeDAO().updateEmployee(employee),
                        updated -> {
                            if (updated) {
                                JOptionPane.showMessageDialog(
                                        this,
                                        "Employee information updated successfully.");

                                showEmployeeDetails(employee, false, session);
                            } else {
                                showError(
                                        "The employee record could not be updated.");
                            }
                        },
                        "The employee information could not be saved.",
                        cancel);

            } catch (DateTimeParseException e) {
                showError("Enter dates in YYYY-MM-DD format.");
            } catch (NumberFormatException e) {
                showError("Enter a valid numeric salary.");
            } catch (IllegalArgumentException e) {
                showError(e.getMessage());
            }
        });

        JScrollPane scroll = new JScrollPane(fields);
        scroll.setPreferredSize(new Dimension(570, 430));

        JPanel content = new JPanel(new BorderLayout());
        content.add(scroll, BorderLayout.CENTER);

        showForm(
                "Edit employee | ID " + employee.getEmpID(),
                content,
                save,
                actions(save, cancel));
    }

    private static String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }

    private void confirmDeleteEmployee(
            Employee employee,
            AccountSession session) {

        String message = """
                Are you sure you want to permanently delete this employee?

                Employee: %s %s
                Employee ID: %d

                WARNING: This action cannot be undone.

                The employee's information, payroll history, address,
                demographic records, job-title assignments, division
                assignments, and linked employee login account will be deleted.
                """.formatted(
                employee.getFname(),
                employee.getLname(),
                employee.getEmpID());

        JButton deleteButton = createButton("Delete employee");
        JButton cancelButton = createButton("Cancel");

        JOptionPane optionPane = new JOptionPane(
                message,
                JOptionPane.WARNING_MESSAGE,
                JOptionPane.DEFAULT_OPTION,
                null,
                new Object[] { deleteButton, cancelButton },
                cancelButton);

        JDialog dialog = optionPane.createDialog(
                this,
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

        Object choice = optionPane.getValue();

        if (choice != deleteButton) {
            return;
        }

        runRequest(
                deleteButton,
                () -> new EmployeeDAO().deleteEmployee(employee.getEmpID()),
                deleted -> {
                    if (deleted) {
                        JOptionPane.showMessageDialog(
                                this,
                                "Employee " + employee.getEmpID()
                                        + " and associated records were permanently deleted.");

                        showEmployeeSearch(session);
                    } else {
                        showError(
                                "The employee record could not be found or was already deleted.");
                    }
                },
                "The employee could not be deleted. No partial deletion was committed.");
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

        JButton run = createButton("Run report");

        JButton back = smallNavigationButton(
                "Back",
                "←",
                () -> showSession(session));

        run.addActionListener(event -> {
            int index = report.getSelectedIndex();
            String title = (String) report.getSelectedItem();

            Callable<String> request;

            try {
                if (index == 0) {
                    LocalDate from = LocalDate.parse(start.getText().strip());
                    LocalDate to = LocalDate.parse(end.getText().strip());

                    if (to.isBefore(from)) {
                        showError(
                                "The end date must be on or after the start date.");
                        return;
                    }

                    request = () -> reportText(
                            "Hire date | Employee",
                            reports.newHires(from, to).stream()
                                    .map(row -> row.hireDate() + " | "
                                            + row.firstName() + " " + row.lastName())
                                    .toList());

                } else if (!hr) {
                    request = () -> reportText(
                            "Pay date | Gross pay | Federal tax | Medicare | Social Security | State tax | 401(k) | Health care",
                            reports.payHistory(session.employeeId()).stream()
                                    .map(row -> "%s | %s | %s | %s | %s | %s | %s | %s".formatted(
                                            row.date(),
                                            row.earnings(),
                                            row.federalTax(),
                                            row.medicare(),
                                            row.socialSecurity(),
                                            row.stateTax(),
                                            row.retirement(),
                                            row.healthCare()))
                                    .toList());

                } else if (index == 3) {
                    request = () -> reportText(
                            "Job title | Employee | ID",
                            reports.employeesByTitle().stream()
                                    .map(row -> "%s | %s %s | %d".formatted(
                                            row.title(),
                                            row.firstName(),
                                            row.lastName(),
                                            row.employeeId()))
                                    .toList());

                } else {
                    YearMonth period = YearMonth.parse(
                            month.getText().strip());

                    request = () -> {
                        var totals = index == 1
                                ? reports.monthlyPayByTitle(period)
                                : reports.monthlyPayByDivision(period);

                        return reportText(
                                index == 1
                                        ? "Job title | Gross pay"
                                        : "Division | Gross pay",
                                totals.stream()
                                        .map(row -> row.group() + " | " + row.grossPay())
                                        .toList());
                    };
                }

            } catch (DateTimeParseException e) {
                showError("Enter a valid date in the requested format.");
                return;
            }

            runRequest(
                    run,
                    request,
                    result -> {
                        JTextArea output = new JTextArea(result, 16, 72);
                        output.setEditable(false);
                        output.setCaretPosition(0);

                        JOptionPane.showMessageDialog(
                                this,
                                new JScrollPane(output),
                                title,
                                JOptionPane.PLAIN_MESSAGE);
                    },
                    "The database could not load the report.",
                    back);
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

    private void showAddEmployee(
            AccountSession session,
            Map<Integer, String> jobTitles) {

        if (jobTitles.isEmpty()) {
            showError(
                    "Add a job title to the database before adding an employee.");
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

        titleIds.forEach(id ->
                titles.addItem(id + " - " + jobTitles.get(id)));

        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 6));

        addField(fields, "First name", first);
        addField(fields, "Last name", last);
        addField(fields, "Email", email);
        addField(fields, "Hire date (YYYY-MM-DD)", hireDate);
        addField(fields, "Salary", salary);
        addField(fields, "Date of birth (YYYY-MM-DD)", birthDate);
        addField(fields, "SSN", ssn);
        addField(fields, "Job title", titles);

        JButton save = createButton("Save employee");

        JButton back = smallNavigationButton(
                "Cancel",
                "←",
                () -> showSession(session));

        save.addActionListener(event -> {
            try {
                LocalDate hire = LocalDate.parse(
                        required(hireDate, "Hire date"));

                LocalDate dob = LocalDate.parse(
                        required(birthDate, "Date of birth"));

                if (dob.isAfter(LocalDate.now()) || dob.isAfter(hire)) {
                    throw new IllegalArgumentException(
                            "Date of birth cannot be after today or the hire date.");
                }

                BigDecimal pay = new BigDecimal(
                        required(salary, "Salary"));

                if (pay.signum() < 0) {
                    throw new IllegalArgumentException(
                            "Salary must be zero or greater.");
                }

                String socialSecurity = ssn.getText().strip();

                if (!socialSecurity.matches(
                        "[0-9]{9}|[0-9]{3}-[0-9]{2}-[0-9]{4}")) {
                    throw new IllegalArgumentException(
                            "Enter a 9-digit SSN.");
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
                        () -> new EmployeeDAO().addEmployee(
                                employee, dob, titleId),
                        id -> {
                            JOptionPane.showMessageDialog(
                                    this,
                                    "Employee added. Employee ID: " + id);

                            showSession(session);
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
        });

        showForm(
                "Add an employee",
                fields,
                save,
                actions(save, back));
    }

    private static String required(JTextField field, String label) {
        String value = field.getText().strip();

        if (value.isEmpty()) {
            throw new IllegalArgumentException(
                    label + " is required.");
        }

        return value;
    }

    private void showForm(
            String title,
            JPanel fields,
            JButton defaultButton,
            JPanel buttons) {

        JPanel form = new JPanel(new BorderLayout(0, 16));
        form.setBackground(WHITE);

        form.add(fields, BorderLayout.CENTER);
        form.add(buttons, BorderLayout.SOUTH);

        showPanel(title, form, defaultButton);
    }

    private static JButton navigationButton(
            String label,
            Runnable action) {

        JButton button = createButton(
                "<html><table width='440' cellpadding='5'>"
                + "<tr>"
                + "<td><font color='#FFFFFF'>" + label + "</font></td>"
                + "</tr>"
                + "</table></html>");

        button.setFont(REGULAR_FONT);
        button.setForeground(WHITE);
        button.setBackground(ACCENT);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setPreferredSize(new Dimension(500, 65));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));

        button.addActionListener(event -> action.run());

        return button;
    }

    private static JButton smallNavigationButton(
            String label,
            String icon,
            Runnable action) {

        String buttonText = label.equals("Back") ? "←" : label;

        JButton button = createButton(buttonText);

        button.setFont(REGULAR_FONT);
        button.setForeground(WHITE);
        button.setBackground(ACCENT);
        button.setPreferredSize(new Dimension(110, 40));
        button.setMinimumSize(new Dimension(110, 40));
        button.setMaximumSize(new Dimension(110, 40));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));

        button.putClientProperty("smallNavigation", true);

        button.addActionListener(event -> action.run());

        return button;
    }

    private static JPanel navigationOptions(JButton... buttons) {
        JPanel panel = new JPanel(new BorderLayout(0, 15));
        panel.setBackground(WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));

        JPanel centeredButtons = new JPanel();
        centeredButtons.setLayout(new BoxLayout(
                centeredButtons, BoxLayout.Y_AXIS));
        centeredButtons.setBackground(WHITE);

        JPanel bottomRight = new JPanel(
                new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 5));
        bottomRight.setBackground(WHITE);

        for (JButton button : buttons) {
            if (button.getClientProperty("smallNavigation") != null) {
                bottomRight.add(button);
            } else {
                button.setAlignmentX(Component.CENTER_ALIGNMENT);
                button.setMaximumSize(new Dimension(500, 65));

                centeredButtons.add(button);
                centeredButtons.add(Box.createVerticalStrut(10));
            }
        }

        panel.add(centeredButtons, BorderLayout.CENTER);

        if (bottomRight.getComponentCount() > 0) {
            panel.add(bottomRight, BorderLayout.SOUTH);
        }

        return panel;
    }

    private static void styleActionButton(JButton button) {
        button.setBackground(ACCENT);
        button.setForeground(WHITE);
        button.setFont(BOLD_FONT);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    private static JPanel actions(JButton... buttons) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(WHITE);

        JPanel centeredButtons = new JPanel(
                new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 8, 5));
        centeredButtons.setBackground(WHITE);

        JPanel bottomRight = new JPanel(
                new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 5));
        bottomRight.setBackground(WHITE);

        for (JButton button : buttons) {
            styleActionButton(button);

            if (button.getClientProperty("smallNavigation") != null) {
                bottomRight.add(button);
            } else {
                centeredButtons.add(button);
            }
        }

        panel.add(centeredButtons, BorderLayout.CENTER);

        if (bottomRight.getComponentCount() > 0) {
            panel.add(bottomRight, BorderLayout.SOUTH);
        }

        return panel;
    }

    private void showPanel(
            String title,
            JPanel body,
            JButton defaultButton) {

        JPanel background = new JPanel(
                new BorderLayout(0, 24));

        background.setBackground(BACKGROUND);
        background.setBorder(
                BorderFactory.createEmptyBorder(35, 45, 35, 45));

        JLabel heading = new JLabel(title);
        heading.setFont(new Font(
                "Avenir Next",
                Font.BOLD,
                23));

        heading.setForeground(FOREGROUND);

        JPanel card = new JPanel(new BorderLayout(0, 20));
        card.setBackground(WHITE);

        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(28, 30, 28, 30)));

        body.setBackground(WHITE);

        JPanel bodyContainer = new JPanel(new BorderLayout());
        bodyContainer.setBackground(WHITE);
        bodyContainer.add(body, BorderLayout.NORTH);

        card.add(bodyContainer, BorderLayout.CENTER);

        background.add(heading, BorderLayout.NORTH);
        background.add(card, BorderLayout.CENTER);

        if (defaultButton.getParent() == null) {
            background.add(defaultButton, BorderLayout.SOUTH);
        }

        setContentPane(background);

        getRootPane().setDefaultButton(defaultButton);

        pack();
        setLocationRelativeTo(null);
    }

    private static void addField(
            JPanel panel,
            String text,
            JComponent field) {

        JLabel label = new JLabel(text);
        label.setLabelFor(field);

        panel.add(label);
        panel.add(field);
    }

    private static void addField(
            JPanel panel,
            JLabel label,
            JComponent field) {

        label.setLabelFor(field);

        panel.add(label);
        panel.add(field);
    }

    private static char[] takePassword(JPasswordField field) {
        char[] password = field.getPassword();
        field.setText("");

        return password;
    }

    private <T> void runRequest(
            JButton button,
            Callable<T> request,
            Consumer<T> success,
            String error,
            JButton... otherButtons) {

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

                    System.err.println("Application request failed:");
                    cause.printStackTrace();

                    showError(cause instanceof IllegalArgumentException
                            ? cause.getMessage()
                            : error);

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();

                    System.err.println("Application request interrupted:");
                    e.printStackTrace();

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
