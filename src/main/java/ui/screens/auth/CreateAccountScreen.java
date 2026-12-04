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

public final class CreateAccountScreen extends AbstractFormScreen {
    private final AccountSession session;
    private final Role fixedRole;

    private JTextField username;
    private JComboBox<Role> role;
    private JTextField employeeId;
    private JPasswordField password;
    private JPasswordField confirmation;
    private JButton create;
    private JButton cancel;

    public CreateAccountScreen(ScreenNavigator navigator, AccountSession session, Role fixedRole) {
        super(navigator);
        this.session = session;
        this.fixedRole = fixedRole;
    }

    @Override
    public String title() {
        return "Create an account";
    }

    @Override
    protected JPanel buildFormBody() {
        username = new JTextField(22);
        role = UiTheme.createComboBox(new Role[] { Role.EMPLOYEE, Role.HR_ADMIN });
        employeeId = new JTextField(22);
        password = new JPasswordField(22);
        confirmation = new JPasswordField(22);

        role.addActionListener(event ->
                employeeId.setEnabled(role.getSelectedItem() == Role.EMPLOYEE));

        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 6));
        UiTheme.addField(fields, "Username", username);

        if (fixedRole == null) {
            UiTheme.addField(fields, "Role", role);
        }
        if (fixedRole != Role.HR_ADMIN) {
            UiTheme.addField(fields, "Existing employee ID", employeeId);
        }

        UiTheme.addField(fields, "Password (15–128 characters)", password);
        UiTheme.addField(fields, "Confirm password", confirmation);
        return fields;
    }

    @Override
    protected JPanel buildActionBar() {
        create = UiTheme.createButton("Create account");
        cancel = UiTheme.smallNavigationButton("Cancel", "←", () -> {
            password.setText("");
            confirmation.setText("");
            goBack();
        });

        create.addActionListener(event -> submit());
        return UiTheme.actions(create, cancel);
    }

    private void goBack() {
        if (fixedRole == null) {
            navigator.showScreen(new AccountManagementMenuScreen(navigator, session));
        } else {
            navigator.showScreen(new RoleMenuScreen(navigator, fixedRole));
        }
    }

    private void submit() {
        Role selectedRole = fixedRole == null ? (Role) role.getSelectedItem() : fixedRole;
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
        char[] secret = UiTheme.takePassword(password);
        char[] repeated = UiTheme.takePassword(confirmation);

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
                    navigator.accountService().createAccount(
                            session, name, selectedRole, linkedId, secret);
                } else {
                    navigator.accountService().registerTestAccount(
                            name, selectedRole, linkedId, secret);
                }
                return name.strip();
            } finally {
                Arrays.fill(secret, '\0');
            }
        }, created -> {
            showInfo("Account created for " + created + ".");
            if (fixedRole == null) {
                navigator.showScreen(new AccountManagementMenuScreen(navigator, session));
            } else {
                navigator.showScreen(SignInScreen.forRole(navigator, fixedRole, created));
            }
        }, "Account creation failed. Check database permissions, username, and employee ID.", cancel);
    }

    @Override
    public JButton defaultButton() {
        return create;
    }

    @Override
    public void onShown() {
        username.requestFocusInWindow();
    }
}
