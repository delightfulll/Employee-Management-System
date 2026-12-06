package ui.screens.auth;

import auth.AccountSession.Role;
import ui.common.AbstractScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;
import ui.screens.session.SessionDashboardScreen;

import javax.swing.JButton;
import javax.swing.JPanel;

/**
 * Menu for one role (HR administrator or employee) with "Log in" and "Create account" buttons.
 *
 * Note: the current start-up flow uses WelcomeScreen instead, but this class is kept as an alternative
 * entry menu and still compiles with the rest of the application.
 */
public final class RoleMenuScreen extends AbstractScreen {
    // Role this menu is for
    private final Role role;
    // The button triggered by Enter
    private JButton defaultBtn;

    /**
     * Creates the role menu.
     *
     * @param navigator the window controller
     * @param role the role the user is signing in as
     */
    public RoleMenuScreen(ScreenNavigator navigator, Role role) {
        super(navigator);
        this.role = role;
    }

    /**
     * Returns the heading for this role.
     *
     * @return the role's display name
     */
    @Override
    public String title() {
        return role == Role.HR_ADMIN ? "HR administrator" : "Employee";
    }

    /**
     * Builds the Log in, Create account and Back buttons.
     *
     * @return the content panel
     */
    @Override
    public JPanel buildContent() {
        // Log in: open the sign-in form for this role
        JButton login = UiTheme.navigationButton(
                "Log in",
                () -> navigator.showScreen(SignInScreen.forRole(navigator, role, "")));

        // Create account: employees must verify their identity first; HR accounts can only be self-created in test mode
        JButton create = UiTheme.navigationButton(
                "Create account",
                () -> {
                    // Employees prove who they are before choosing a username
                    if (role == Role.EMPLOYEE) {
                        navigator.showScreen(new EmployeeVerificationScreen(navigator));
                    } else if (navigator.accountService().testRegistrationEnabled()) {
                        // HR accounts normally come from another administrator, unless test registration is switched on
                        navigator.showScreen(new CreateAccountScreen(navigator, null, role));
                    } else {
                        // otherwise the user is told how to get an account
                        showError("Account creation from this menu is available in test mode. Contact HR for an account.");
                    }
                });

        // Back returns to the welcome page
        JButton back = UiTheme.smallNavigationButton(
                "Back",
                "←",
                () -> navigator.showScreen(new WelcomeScreen(navigator)));

        // Pressing Enter performs the Log in action
        defaultBtn = login;
        return UiTheme.navigationOptions(login, create, back);
    }

    /**
     * Returns the default (Enter) button.
     *
     * @return the log in button
     */
    @Override
    public JButton defaultButton() {
        return defaultBtn;
    }

    /**
     * Creates a sign-in screen that returns to this role menu after Back and goes to the dashboard after success.
     *
     * @param navigator the window controller
     * @param role the role signing in
     * @param username username to prefill
     * @return the sign-in screen
     */
    static SignInScreen signInForRole(ScreenNavigator navigator, Role role, String username) {
        return new SignInScreen(
                navigator,
                "Log in",
                username,
                role,
                () -> navigator.showScreen(new RoleMenuScreen(navigator, role)),
                session -> navigator.showScreen(new SessionDashboardScreen(navigator, session)));
    }
}
