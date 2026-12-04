package ui.screens.auth;

import auth.AccountSession.Role;
import ui.common.AbstractFormScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.GridLayout;

public final class EmployeeVerificationScreen extends AbstractFormScreen {
    private JTextField firstName;
    private JTextField lastName;
    private JTextField ssn;
    private JTextField employeeId;
    private JButton verify;
    private JButton back;

    public EmployeeVerificationScreen(ScreenNavigator navigator) {
        super(navigator);
    }

    @Override
    public String title() {
        return "Verify your employee record";
    }

    @Override
    protected JPanel buildFormBody() {
        firstName = new JTextField(22);
        lastName = new JTextField(22);
        ssn = UiTheme.createSsnField();
        employeeId = new JTextField(22);

        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 6));
        UiTheme.addField(fields, "First name", firstName);
        UiTheme.addField(fields, "Last name", lastName);
        UiTheme.addField(fields, "SSN (XXX-XX-XXXX)", ssn);
        UiTheme.addField(fields, "Employee ID (optional)", employeeId);
        return fields;
    }

    @Override
    protected JPanel buildActionBar() {
        verify = UiTheme.createButton("Verify identity");
        back = UiTheme.smallNavigationButton(
                "Back",
                "←",
                () -> navigator.showScreen(new RoleMenuScreen(navigator, Role.EMPLOYEE)));

        verify.addActionListener(event -> submit());
        return UiTheme.actions(verify, back);
    }

    private void submit() {
        String first = firstName.getText().strip();
        String last = lastName.getText().strip();
        String idText = employeeId.getText().strip();

        if (first.isEmpty() || last.isEmpty()) {
            showError("First name and last name are required.");
            return;
        }

        String socialSecurity;
        try {
            socialSecurity = requireFormattedSsn(ssn.getText());
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
            return;
        }

        Integer id = null;
        if (!idText.isEmpty()) {
            try {
                id = Integer.valueOf(idText);
            } catch (NumberFormatException e) {
                showError("Enter a valid employee ID.");
                return;
            }
        }

        Integer parsedId = id;
        back.setEnabled(false);

        runRequest(
                verify,
                () -> navigator.accountService().verifyEmployeeForRegistration(
                        first, last, socialSecurity, parsedId),
                verified -> navigator.showScreen(new EmployeeAccountSetupScreen(
                        navigator, verified, first, last, socialSecurity, parsedId)),
                "Could not verify employee record. Check database connectivity.",
                back);
    }

    @Override
    public JButton defaultButton() {
        return verify;
    }

    @Override
    public void onShown() {
        firstName.requestFocusInWindow();
    }
}
