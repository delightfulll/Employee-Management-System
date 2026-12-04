package ui.screens.auth;

import auth.AccountSession.Role;
import ui.common.AbstractScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;
import ui.screens.session.SessionDashboardScreen;

import javax.swing.JButton;
import javax.swing.JPanel;

public final class RoleMenuScreen extends AbstractScreen {
    private final Role role;
    private JButton defaultBtn;

    public RoleMenuScreen(ScreenNavigator navigator, Role role) {
        super(navigator);
        this.role = role;
    }

    @Override
    public String title() {
        return role == Role.HR_ADMIN ? "HR administrator" : "Employee";
    }

    @Override
    public JPanel buildContent() {
        JButton login = UiTheme.navigationButton(
                "Log in",
                () -> navigator.showScreen(SignInScreen.forRole(navigator, role, "")));

        JButton create = UiTheme.navigationButton(
                "Create account",
                () -> {
                    if (role == Role.EMPLOYEE) {
                        navigator.showScreen(new EmployeeVerificationScreen(navigator));
                    } else if (navigator.accountService().testRegistrationEnabled()) {
                        navigator.showScreen(new CreateAccountScreen(navigator, null, role));
                    } else {
                        showError("Account creation from this menu is available in test mode. Contact HR for an account.");
                    }
                });

        JButton back = UiTheme.smallNavigationButton(
                "Back",
                "←",
                () -> navigator.showScreen(new WelcomeScreen(navigator)));

        defaultBtn = login;
        return UiTheme.navigationOptions(login, create, back);
    }

    @Override
    public JButton defaultButton() {
        return defaultBtn;
    }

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
