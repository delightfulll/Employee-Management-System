package ui.screens.auth;

import auth.AccountSession;
import ui.common.AbstractScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;

import javax.swing.JButton;
import javax.swing.JPanel;

/**
 * Menu shown after an HR administrator signs in to the stand-alone account management tool.
 * From here the administrator can create accounts or log out.
 */
public final class AccountManagementMenuScreen extends AbstractScreen {
    // The signed-in administrator (needed to authorize account creation)
    private final AccountSession session;
    // The button triggered by Enter
    private JButton defaultBtn;

    /**
     * Creates the menu.
     *
     * @param navigator the window controller
     * @param session the signed-in administrator
     */
    public AccountManagementMenuScreen(ScreenNavigator navigator, AccountSession session) {
        super(navigator);
        this.session = session;
    }

    /**
     * Returns the heading showing who is signed in.
     *
     * @return the heading text
     */
    @Override
    public String title() {
        return "Signed in as " + session.username();
    }

    /**
     * Builds the Create account and Log out buttons.
     *
     * @return the content panel
     */
    @Override
    public JPanel buildContent() {
        // Opens the account creation form; the session proves the user is an HR administrator
        JButton create = UiTheme.navigationButton(
                "Create account",
                () -> navigator.showScreen(new CreateAccountScreen(navigator, session, null)));

        // Log out returns to the management sign-in screen
        JButton logout = UiTheme.smallNavigationButton(
                "Log out",
                "↪",
                () -> navigator.showScreen(SignInScreen.forManagement(navigator)));

        // Enter key triggers Create account
        defaultBtn = create;
        return UiTheme.navigationOptions(create, logout);
    }

    /**
     * Returns the default (Enter) button.
     *
     * @return the create account button
     */
    @Override
    public JButton defaultButton() {
        return defaultBtn;
    }
}
