package ui.screens.auth;

import auth.AccountSession;
import auth.AccountSession.Role;
import ui.common.AbstractFormScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.GridLayout;
import java.util.Arrays;

/**
 * Form for creating a new login account.
 *
 * Used in two ways: (1) an HR administrator creates any account from the account
 * management tool (session is set, role is chosen in the form), or (2) a
 * fixed-role account is created during test registration (no session, role is fixed).
 */
public final class CreateAccountScreen extends AbstractFormScreen {
    // The signed-in administrator (null in test registration)
    private final AccountSession session;
    // Role fixed by the caller, or null when the administrator may choose it
    private final Role fixedRole;

    // Form fields and buttons, created in buildFormBody() and buildActionBar()
    private JTextField username;
    private JComboBox<Role> role;
    private JTextField employeeId;
    private JPasswordField password;
    private JPasswordField confirmation;
    private JButton create;
    private JButton cancel;

    /**
     * Creates the screen.
     *
     * @param navigator the window controller
     * @param session the signed-in HR administrator, or null for test registration
     * @param fixedRole the role to create, or null to let the user choose
     */
    public CreateAccountScreen(ScreenNavigator navigator, AccountSession session, Role fixedRole) {
        super(navigator);
        this.session = session;
        this.fixedRole = fixedRole;
    }

    /**
     * Returns the heading.
     *
     * @return the title
     */
    @Override
    public String title() {
        return "Create an account";
    }

    /**
     * Builds the input fields.
     *
     * @return the form body
     */
    @Override
    protected JPanel buildFormBody() {
        username = new JTextField(22);
        // Only these two roles exist
        role = UiTheme.createComboBox(new Role[] { Role.EMPLOYEE, Role.HR_ADMIN });
        employeeId = new JTextField(22);
        password = new JPasswordField(22);
        confirmation = new JPasswordField(22);

        // The employee ID is only needed for employee accounts, so disable it for HR accounts
        role.addActionListener(event ->
                employeeId.setEnabled(role.getSelectedItem() == Role.EMPLOYEE));

        // One column, one row per field
        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 6));
        UiTheme.addField(fields, "Username", username);

        // Role selector shown only if the caller did not fix the role
        if (fixedRole == null) {
            UiTheme.addField(fields, "Role", role);
        }
        // HR accounts are not linked to an employee record
        if (fixedRole != Role.HR_ADMIN) {
            UiTheme.addField(fields, "Existing employee ID", employeeId);
        }

        UiTheme.addField(fields, "Password (15–128 characters)", password);
        UiTheme.addField(fields, "Confirm password", confirmation);
        return fields;
    }

    /**
     * Builds the Create account and Cancel buttons.
     *
     * @return the action bar
     */
    @Override
    protected JPanel buildActionBar() {
        create = UiTheme.createButton("Create account");
        // Cancel wipes both password fields before leaving
        cancel = UiTheme.smallNavigationButton("Cancel", "←", () -> {
            password.setText("");
            confirmation.setText("");
            goBack();
        });

        create.addActionListener(event -> submit());
        return UiTheme.actions(create, cancel);
    }

    /**
     * Returns to the previous screen: the management menu or the welcome page.
     */
    private void goBack() {
        if (fixedRole == null) {
            navigator.showScreen(new AccountManagementMenuScreen(navigator, session));
        } else {
            navigator.showScreen(new WelcomeScreen(navigator));
        }
    }

    /**
     * Handles the Create account button: validates input, then creates the account in the background.
     */
    private void submit() {
        // Role comes from the caller or from the drop-down
        Role selectedRole = fixedRole == null ? (Role) role.getSelectedItem() : fixedRole;
        Integer id = null;

        // Employee accounts need a numeric employee ID
        if (selectedRole == Role.EMPLOYEE) {
            try {
                id = Integer.valueOf(employeeId.getText().strip());
            } catch (NumberFormatException e) {
                showError("Enter a valid employee ID.");
                return;
            }
        }

        // Copies are needed because lambdas may only use effectively final variables
        Integer linkedId = id;
        String name = username.getText();
        // Reading the password fields also clears them
        char[] secret = UiTheme.takePassword(password);
        char[] repeated = UiTheme.takePassword(confirmation);

        // Both passwords must be identical; the repeated copy is erased right away
        boolean matches = Arrays.equals(secret, repeated);
        Arrays.fill(repeated, '\0');

        // Mismatch: wipe the remaining password and stop
        if (!matches) {
            Arrays.fill(secret, '\0');
            showError("Passwords did not match.");
            return;
        }

        // Prevent leaving while the request is running
        cancel.setEnabled(false);

        // Create the account off the UI thread
        runRequest(create, () -> {
            try {
                // With a session, the service checks that it is an HR administrator; without one, test registration must be enabled
                if (fixedRole == null) {
                    navigator.accountService().createAccount(
                            session, name, selectedRole, linkedId, secret);
                } else {
                    navigator.accountService().registerTestAccount(
                            name, selectedRole, linkedId, secret);
                }
                return name.strip();
            } finally {
                // Always erase the password from memory
                Arrays.fill(secret, '\0');
            }
        }, created -> {
            // On success, confirm and move on to the right screen
            showInfo("Account created for " + created + ".");
            if (fixedRole == null) {
                navigator.showScreen(new AccountManagementMenuScreen(navigator, session));
            } else {
                navigator.showScreen(SignInScreen.forRole(navigator, fixedRole, created));
            }
        }, "Account creation failed. Check database permissions, username, and employee ID.", cancel);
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
