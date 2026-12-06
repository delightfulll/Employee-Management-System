package ui.screens.auth;
import ui.common.AbstractFormScreen;
import ui.common.ScreenNavigator;
import ui.common.UiTheme;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.GridLayout;

/**
 * First step of employee self-registration.
 * The employee proves their identity by entering name and SSN (and optionally their
 * employee ID). Only if the data matches an employee without an account can they
 * continue to EmployeeAccountSetupScreen to choose a username and password.
 */
public final class EmployeeVerificationScreen extends AbstractFormScreen {
    // Input fields and buttons created in buildFormBody() and buildActionBar()
    private JTextField firstName;
    private JTextField lastName;
    private JTextField ssn;
    private JTextField employeeId;
    private JButton verify;
    private JButton back;

    /**
     * Creates the screen.
     *
     * @param navigator the window controller
     */
    public EmployeeVerificationScreen(ScreenNavigator navigator) {
        super(navigator);
    }

    @Override
    /**
     * Returns the heading.
     *
     * @return the title
     */
    public String title() {
        return "Verify your employee record";
    }

    @Override
    /**
     * Builds the verification fields. The SSN field formats input automatically.
     *
     * @return the form body
     */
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

    /**
     * Builds the Verify and Back buttons.
     *
     * @return the action bar
     */
    @Override
    protected JPanel buildActionBar() {
        verify = UiTheme.createButton("Verify identity");
        back = UiTheme.smallNavigationButton(
                "Back",
                "←",
                () -> navigator.showScreen(new WelcomeScreen(navigator)));
        verify.addActionListener(event -> submit());
        return UiTheme.actions(verify, back);
    }

    /**
     * Validates the form and verifies the employee in the background.
     */
    private void submit() {
        // Trim the input
        String first = firstName.getText().strip();
        String last = lastName.getText().strip();
        String idText = employeeId.getText().strip();

        // Names are mandatory
        if (first.isEmpty() || last.isEmpty()) {
            showError("First name and last name are required.");
            return;
        }

        // SSN format is checked by a shared helper in AbstractScreen
        String socialSecurity;
        try {
            socialSecurity = requireFormattedSsn(ssn.getText());
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
            return;
        }

        // Employee ID is optional but must be a number when given
        Integer id = null;
        if (!idText.isEmpty()) {
            try {
                id = Integer.valueOf(idText);
            } catch (NumberFormatException e) {
                showError("Enter a valid employee ID.");
                return;
            }
        }

        // Lambda needs an effectively final copy
        Integer parsedId = id;
        back.setEnabled(false);

        // On success, pass the verified employee and the entered details to the next step
        runRequest(
                verify,
                () -> navigator.accountService().verifyEmployeeForRegistration(
                        first, last, socialSecurity, parsedId),
                verified -> navigator.showScreen(new EmployeeAccountSetupScreen(
                        navigator, verified, first, last, socialSecurity, parsedId)),
                "Could not verify employee record. Check database connectivity.",
                back);
    }

    /**
     * Returns the default (Enter) button.
     *
     * @return the verify button
     */
    @Override
    public JButton defaultButton() {
        return verify;
    }

    /**
     * Puts the cursor in the first name field.
     */
    @Override
    public void onShown() {
        firstName.requestFocusInWindow();
    }
}
