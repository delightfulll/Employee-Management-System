package ui.screens.auth;

import auth.AccountSession;
import ui.common.AbstractScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;

import javax.swing.JButton;
import javax.swing.JPanel;

public final class AccountManagementMenuScreen extends AbstractScreen {
    private final AccountSession session;
    private JButton defaultBtn;

    public AccountManagementMenuScreen(ScreenNavigator navigator, AccountSession session) {
        super(navigator);
        this.session = session;
    }

    @Override
    public String title() {
        return "Signed in as " + session.username();
    }

    @Override
    public JPanel buildContent() {
        JButton create = UiTheme.navigationButton(
                "Create account",
                () -> navigator.showScreen(new CreateAccountScreen(navigator, session, null)));

        JButton logout = UiTheme.smallNavigationButton(
                "Log out",
                "↪",
                () -> navigator.showScreen(SignInScreen.forManagement(navigator)));

        defaultBtn = create;
        return UiTheme.navigationOptions(create, logout);
    }

    @Override
    public JButton defaultButton() {
        return defaultBtn;
    }
}
