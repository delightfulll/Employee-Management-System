package ui.screens.auth;

import auth.AccountService.VerifiedEmployee;
import auth.AccountSession.Role;
import ui.common.AbstractFormScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.Arrays;

/**
 * Second step of employee self-registration: the verified employee chooses a username
 * and password. The verification details are passed in again and re-checked by the
 * service when the account is created, so the data cannot be tampered with between steps.
 */
public final class EmployeeAccountSetupScreen extends AbstractFormScreen {
    // Result of the first step (matched employee)
    private final VerifiedEmployee verified;
    // The original inputs, needed to repeat the verification when saving
    private final String firstName;
    private final String lastName;
    private final String ssn;
    private final Integer employeeId;

    // Form fields and buttons created in buildFormBody() and buildActionBar()
    private JTextField username;
    private JPasswordField password;
    private JPasswordField confirmation;
    private JButton create;
    private JButton back;

    /**
     * Creates the screen.
     *
     * @param navigator the window controller
     * @param verified the employee found by the verification step
     * @param firstName the first name entered earlier
     * @param lastName the last name entered earlier
     * @param ssn the SSN entered earlier
     * @param employeeId the employee ID entered earlier (may be null)
     */
    public EmployeeAccountSetupScreen(
            ScreenNavigator navigator,
            VerifiedEmployee verified,
            String firstName,
            String lastName,
            String ssn,
            Integer employeeId) {
        super(navigator);
        this.verified = verified;
        this.firstName = firstName;
        this.lastName = lastName;
        this.ssn = ssn;
        this.employeeId = employeeId;
    }

    /**
     * Returns the heading.
     *
     * @return the title
     */
    @Override
    public String title() {
        return "Set up your account";
    }

    /**
     * Builds the confirmation box and the username/password fields.
     *
     * @return the form body
     */
    @Override
    protected JPanel buildFormBody() {
        username = new JTextField(22);
        password = new JPasswordField(22);
        confirmation = new JPasswordField(22);

        // Box that shows who was verified, so the user can check it is correct
        JPanel infoPanel = new JPanel(new GridLayout(0, 1, 0, 4));
        infoPanel.setBackground(UiTheme.BACKGROUND);
        infoPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));

        JLabel verifiedLabel = new JLabel(
                "Verified: " + verified.firstName() + " " + verified.lastName()
                        + " (ID: " + verified.employeeId() + ")");
        verifiedLabel.setFont(UiTheme.BOLD_FONT);
        infoPanel.add(verifiedLabel);

        if (verified.email() != null && !verified.email().isBlank()) {
            infoPanel.add(new JLabel("Email: " + verified.email()));
        }

        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 6));
        UiTheme.addField(fields, "Username", username);
        UiTheme.addField(fields, "Password (15–128 characters)", password);
        UiTheme.addField(fields, "Confirm password", confirmation);

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setBackground(UiTheme.WHITE);
        body.add(infoPanel, BorderLayout.NORTH);
        body.add(fields, BorderLayout.CENTER);
        return body;
    }

    @Override
    /**
     * Builds the Create account and Back buttons.
     *
     * @return the action bar
     */
    protected JPanel buildActionBar() {
        create = UiTheme.createButton("Create account");
        // Back clears the passwords and returns to the verification step
        back = UiTheme.smallNavigationButton("Back", "←", () -> {
            password.setText("");
            confirmation.setText("");
            navigator.showScreen(new EmployeeVerificationScreen(navigator));
        });

        create.addActionListener(event -> submit());
        return UiTheme.actions(create, back);
    }

    /**
     * Validates the passwords and creates the account in the background.
     */
    private void submit() {
        String name = username.getText();
        // Reading the password fields also clears them
        char[] secret = UiTheme.takePassword(password);
        char[] repeated = UiTheme.takePassword(confirmation);

        // Both passwords must match
        boolean matches = Arrays.equals(secret, repeated);
        Arrays.fill(repeated, '\0');

        if (!matches) {
            Arrays.fill(secret, '\0');
            showError("Passwords did not match.");
            return;
        }

        // Block the Back button while saving
        back.setEnabled(false);

        // The service verifies the employee again and then inserts the account
        runRequest(create, () -> {
            try {
                navigator.accountService().registerEmployeeAccount(
                        firstName, lastName, ssn, employeeId, name, secret);
                return name.strip();
            } finally {
                // Always erase the password from memory
                Arrays.fill(secret, '\0');
            }
        }, created -> {
            // On success, confirm and take the user to the sign-in screen with the username prefilled
            showInfo("Account created for " + created + ".");
            navigator.showScreen(SignInScreen.forRole(navigator, Role.EMPLOYEE, created));
        }, "Account creation failed. Check database permissions and username.", back);
    }

    /**
     * Returns the default (Enter) button.
     *
     * @return the create account button
     */
    @Override
    public JButton defaultButton() {
        return create;
    }

    /**
     * Puts the cursor in the username field.
     */
    @Override
    public void onShown() {
        username.requestFocusInWindow();
    }
}
