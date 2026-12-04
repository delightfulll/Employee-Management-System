package ui.screens.auth;

import auth.AccountSession.Role;
import ui.common.AbstractScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;

import javax.swing.JButton;
import javax.swing.JPanel;

public final class WelcomeScreen extends AbstractScreen {
    private JButton defaultBtn;

    public WelcomeScreen(ScreenNavigator navigator) {
        super(navigator);
    }

    @Override
    public String title() {
        return "Welcome to the Employee Management System";
    }

    @Override
    public JPanel buildContent() {
        JButton hr = UiTheme.navigationButton(
                "HR administrator",
                () -> navigator.showScreen(new RoleMenuScreen(navigator, Role.HR_ADMIN)));

        JButton employee = UiTheme.navigationButton(
                "Employee",
                () -> navigator.showScreen(new RoleMenuScreen(navigator, Role.EMPLOYEE)));

        defaultBtn = hr;
        return UiTheme.navigationOptions(hr, employee);
    }

    @Override
    public JButton defaultButton() {
        return defaultBtn;
    }
}
