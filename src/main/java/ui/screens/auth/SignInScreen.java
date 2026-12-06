package ui.screens.auth;

import auth.AccountSession;
import auth.AccountSession.Role;
import dao.EmployeeDAO;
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

/**
 * Form screen for signing in.
 *
 * One class serves several situations: the Back action and what happens after a
 * successful sign-in are supplied by the caller (as a Runnable and a Consumer), so
 * this screen does not need to know where it is used. Static factory methods create
 * the common configurations (for a role, or for the account-management tool).
 */
public final class SignInScreen extends AbstractFormScreen {
    // Configuration supplied by the creator of the screen
    private final String title;
    private final String initialUsername;
    private final Role role;
    private final Runnable goBack;
    private final Consumer<AccountSession> onSuccess;

    // Form components, created in buildFormBody() and buildActionBar()
    private JTextField username;
    private JPasswordField password;
    private JButton signIn;
    private JButton back;

    /**
     * Creates a sign-in screen.
     *
     * @param navigator the window controller
     * @param title heading text
     * @param initialUsername username to prefill (may be empty)
     * @param role the role required for this sign-in; the account must have exactly this role
     * @param goBack action for the Back button, or null for no Back button
     * @param onSuccess action to run with the new session after a successful sign-in
     */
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

    /**
     * Creates a sign-in screen for a role in the full application.
     * After sign-in, an employee whose profile is incomplete is sent to the Complete Profile
     * screen; everyone else goes straight to the dashboard.
     *
     * @param navigator the window controller
     * @param role the role signing in
     * @param username username to prefill
     * @return the configured sign-in screen
     */
    public static SignInScreen forRole(ScreenNavigator navigator, Role role, String username) {
        return new SignInScreen(
                navigator,
                "Log in",
                username,
                role,
                () -> navigator.showScreen(new WelcomeScreen(navigator)),
                // Back returns to the welcome page
                session -> {
                    // After sign-in: employees may need to finish their profile first
                    if (session.role() == Role.EMPLOYEE && session.employeeId() != null) {
                        // Load the employee's profile in the background (a hidden dummy button is used because no real button triggered this request)
                        navigator.runRequest(
                                new JButton(),
                                () -> new EmployeeDAO().getEmployeeForEdit(session.employeeId()),
                                emp -> {
                                    // Missing personal details: ask the employee to complete them
                                    if (CompleteProfileScreen.needsCompletion(emp)) {
                                        navigator.showInfo(
                                                "Some of your personal or emergency contact details are missing.\n"
                                                        + "Please review and complete your information.");
                                        navigator.showScreen(
                                                new CompleteProfileScreen(navigator, session, emp));
                                    } else {
                                        // Profile complete: go to the dashboard
                                        navigator.showScreen(
                                                new SessionDashboardScreen(navigator, session));
                                    }
                                },
                                "Could not load your employee profile.");
                    } else {
                        // HR administrators go straight to the dashboard
                        navigator.showScreen(new SessionDashboardScreen(navigator, session));
                    }
                });
    }

    /**
     * Creates a sign-in screen for the account-management tool (HR administrators only, no Back button).
     *
     * @param navigator the window controller
     * @return the configured sign-in screen
     */
    public static SignInScreen forManagement(ScreenNavigator navigator) {
        return new SignInScreen(
                navigator,
                "Sign in to manage accounts",
                "",
                Role.HR_ADMIN,
                null,
                session -> navigator.showScreen(new AccountManagementMenuScreen(navigator, session)));
    }

    /**
     * Returns the heading text.
     *
     * @return the title
     */
    @Override
    public String title() {
        return title;
    }

    @Override
    /**
     * Builds the username and password fields.
     *
     * @return the form body
     */
    protected JPanel buildFormBody() {
        username = new JTextField(initialUsername, 22);
        password = new JPasswordField(22);

        // One column, one row per field
        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 6));
        UiTheme.addField(fields, "Username", username);
        UiTheme.addField(fields, "Password", password);
        return fields;
    }

    @Override
    /**
     * Builds the Sign in and Back buttons.
     *
     * @return the action bar
     */
    protected JPanel buildActionBar() {
        signIn = UiTheme.createButton("Sign in");
        // Back clears the password first so it does not stay on screen
        back = UiTheme.smallNavigationButton("Back", "←", () -> {
            password.setText("");
            if (goBack != null) {
                goBack.run();
            }
        });

        signIn.addActionListener(event -> submit());

        // Omit Back when there is nowhere to go back to
        return goBack == null ? UiTheme.actions(signIn) : UiTheme.actions(signIn, back);
    }

    /**
     * Handles the Sign in button: reads the credentials and authenticates in the background.
     */
    private void submit() {
        String name = username.getText();
        // takePassword clears the field so the password is not left in the interface
        char[] secret = UiTheme.takePassword(password);

        // Authentication runs off the UI thread because it hashes the password and queries the database
        runRequest(signIn, () -> {
            try {
                return navigator.accountService().authenticate(name, secret)
                        // Accept the account only if it has the role this screen is for
                        .filter(session -> session.role() == role)
                        .orElse(null);
            } finally {
                // Always overwrite the password characters in memory
                Arrays.fill(secret, '\0');
            }
        }, session -> {
            // A null session means wrong credentials or the wrong role (the message is deliberately vague)
            if (session == null) {
                showError("Invalid username or password for the selected role.");
                password.requestFocusInWindow();
            } else {
                onSuccess.accept(session);
            }
        }, "Sign-in is unavailable. Check database connectivity and account setup.", back);
    }

    /**
     * Returns the default (Enter) button.
     *
     * @return the sign in button
     */
    @Override
    public JButton defaultButton() {
        return signIn;
    }

    /**
     * Puts the cursor in the password field if the username is already filled in, otherwise in the username field.
     */
    @Override
    public void onShown() {
        (initialUsername.isEmpty() ? username : password).requestFocusInWindow();
    }
}
