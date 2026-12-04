package ui.screens.auth;

import auth.AccountSession;
import auth.AccountSession.Role;
import dao.EmployeeDAO;
import model.Employee;
import ui.common.AbstractFormScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;
import ui.screens.employee.CompleteProfileScreen;
import ui.screens.session.SessionDashboardScreen;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.GridLayout;
import java.util.Arrays;
import java.util.function.Consumer;

public final class SignInScreen extends AbstractFormScreen {
    private final String title;
    private final String initialUsername;
    private final Role role;
    private final Runnable goBack;
    private final Consumer<AccountSession> onSuccess;

    private JTextField username;
    private JPasswordField password;
    private JButton signIn;
    private JButton back;

    public SignInScreen(
            ScreenNavigator navigator,
            String title,
            String initialUsername,
            Role role,
            Runnable goBack,
            Consumer<AccountSession> onSuccess) {
        super(navigator);
        this.title = title;
        this.initialUsername = initialUsername;
        this.role = role;
        this.goBack = goBack;
        this.onSuccess = onSuccess;
    }

    public static SignInScreen forRole(ScreenNavigator navigator, Role role, String username) {
        return new SignInScreen(
                navigator,
                "Log in",
                username,
                role,
                () -> navigator.showScreen(new RoleMenuScreen(navigator, role)),
                session -> {
                    if (session.role() == Role.EMPLOYEE && session.employeeId() != null) {
                        navigator.runRequest(
                                new JButton(),
                                () -> new EmployeeDAO().getEmployeeForEdit(session.employeeId()),
                                emp -> {
                                    if (CompleteProfileScreen.needsCompletion(emp)) {
                                        navigator.showInfo(
                                                "Some of your personal or emergency contact details are missing.\n"
                                                        + "Please review and complete your information.");
                                        navigator.showScreen(
                                                new CompleteProfileScreen(navigator, session, emp));
                                    } else {
                                        navigator.showScreen(
                                                new SessionDashboardScreen(navigator, session));
                                    }
                                },
                                "Could not load your employee profile.");
                    } else {
                        navigator.showScreen(new SessionDashboardScreen(navigator, session));
                    }
                });
    }

    public static SignInScreen forManagement(ScreenNavigator navigator) {
        return new SignInScreen(
                navigator,
                "Sign in to manage accounts",
                "",
                Role.HR_ADMIN,
                null,
                session -> navigator.showScreen(new AccountManagementMenuScreen(navigator, session)));
    }

    @Override
    public String title() {
        return title;
    }

    @Override
    protected JPanel buildFormBody() {
        username = new JTextField(initialUsername, 22);
        password = new JPasswordField(22);

        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 6));
        UiTheme.addField(fields, "Username", username);
        UiTheme.addField(fields, "Password", password);
        return fields;
    }

    @Override
    protected JPanel buildActionBar() {
        signIn = UiTheme.createButton("Sign in");
        back = UiTheme.smallNavigationButton("Back", "←", () -> {
            password.setText("");
            if (goBack != null) {
                goBack.run();
            }
        });

        signIn.addActionListener(event -> submit());

        return goBack == null ? UiTheme.actions(signIn) : UiTheme.actions(signIn, back);
    }

    private void submit() {
        String name = username.getText();
        char[] secret = UiTheme.takePassword(password);

        runRequest(signIn, () -> {
            try {
                return navigator.accountService().authenticate(name, secret)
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
    }

    @Override
    public JButton defaultButton() {
        return signIn;
    }

    @Override
    public void onShown() {
        (initialUsername.isEmpty() ? username : password).requestFocusInWindow();
    }
}
