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

public final class EmployeeAccountSetupScreen extends AbstractFormScreen {
    private final VerifiedEmployee verified;
    private final String firstName;
    private final String lastName;
    private final String ssn;
    private final Integer employeeId;

    private JTextField username;
    private JPasswordField password;
    private JPasswordField confirmation;
    private JButton create;
    private JButton back;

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

    @Override
    public String title() {
        return "Set up your account";
    }

    @Override
    protected JPanel buildFormBody() {
        username = new JTextField(22);
        password = new JPasswordField(22);
        confirmation = new JPasswordField(22);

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
    protected JPanel buildActionBar() {
        create = UiTheme.createButton("Create account");
        back = UiTheme.smallNavigationButton("Back", "←", () -> {
            password.setText("");
            confirmation.setText("");
            navigator.showScreen(new EmployeeVerificationScreen(navigator));
        });

        create.addActionListener(event -> submit());
        return UiTheme.actions(create, back);
    }

    private void submit() {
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

        back.setEnabled(false);

        runRequest(create, () -> {
            try {
                navigator.accountService().registerEmployeeAccount(
                        firstName, lastName, ssn, employeeId, name, secret);
                return name.strip();
            } finally {
                Arrays.fill(secret, '\0');
            }
        }, created -> {
            showInfo("Account created for " + created + ".");
            navigator.showScreen(SignInScreen.forRole(navigator, Role.EMPLOYEE, created));
        }, "Account creation failed. Check database permissions and username.", back);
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
