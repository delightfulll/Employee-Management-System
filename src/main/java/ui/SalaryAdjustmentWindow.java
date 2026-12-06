package ui;

import java.util.ArrayList;
import java.util.concurrent.Callable;
import java.util.function.Supplier;
import auth.AccountSession;
import auth.AccountSession.Role;
import dao.SalaryAdjustmentDAO;
import dao.SalaryAdjustmentDAO.BatchSummary;
import dao.SalaryAdjustmentDAO.EmployeeSalary;

import ui.common.NavIcon;
import ui.common.Tables;
import ui.common.UiTheme;

import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.text.NumberFormat;
import java.util.Locale;
import java.awt.Component;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Dialog-based workflow for HR administrators to raise salaries by a percentage within a
 * salary range, or to undo the most recent raise.
 *
 * This class is only the presentation layer. It collects input, shows previews and
 * confirmations, and runs the work through SalaryAdjustmentDAO in the background, so the
 * salary rules themselves live in the DAO. The class is a static utility with a private
 * constructor.
 */
public final class SalaryAdjustmentWindow {

    // Private constructor: this is a static utility class
    private SalaryAdjustmentWindow() {
    }

    /**
     * Opens the salary management menu. Only HR administrators are allowed in.
     *
     * @param parent the window the dialogs belong to
     * @param session the signed-in user, checked for the HR administrator role
     */
    public static void open(JFrame parent, AccountSession session) {
        // Authorization check: refuse everyone except HR administrators
        if (session == null || session.role() != Role.HR_ADMIN) {
            JOptionPane.showMessageDialog(
                    parent,
                    "Only HR administrators can manage salary increases.",
                    "Access restricted",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Two big choices plus a Cancel link
        JButton increaseButton = UiTheme.menuButton(
                "Increase salaries by range",
                "Raise pay for employees within a salary range",
                NavIcon.Kind.MONEY);
        JButton revertButton = UiTheme.menuButton(
                "Revert recent salary increase",
                "Undo the latest increase",
                NavIcon.Kind.UNDO);
        JButton cancelButton = UiTheme.linkButton("Cancel");

        // Stack the two choices vertically
        JPanel choices = new JPanel(new GridLayout(0, 1, 0, 10));
        choices.add(increaseButton);
        choices.add(revertButton);

        // A JOptionPane provides the dialog frame; the custom buttons replace the standard OK/Cancel
        JOptionPane optionPane = new JOptionPane(
                new Object[]{"Choose a salary adjustment action.", choices},
                JOptionPane.PLAIN_MESSAGE,
                JOptionPane.DEFAULT_OPTION,
                null,
                new Object[]{cancelButton},
                cancelButton);

        JDialog dialog = optionPane.createDialog(parent, "Salary management");

        // Each choice closes the menu and starts its own workflow
        increaseButton.addActionListener(event -> {
            dialog.dispose();
            increaseSalaries(parent);
        });

        revertButton.addActionListener(event -> {
            dialog.dispose();
            revertRecentIncrease(parent);
        });

        cancelButton.addActionListener(event -> dialog.dispose());

        dialog.setVisible(true);
    }

    /**
     * Shows a Yes/No dialog that uses the application's themed buttons. "No" is the default, so pressing Enter cannot confirm by accident.
     *
     * @param parent the component the dialog belongs to
     * @param message the content to show
     * @param title the dialog title
     * @param messageType the JOptionPane message type (unused by the custom layout, kept for symmetry)
     * @return YES_OPTION if the user clicked Yes, otherwise NO_OPTION
     */
    private static int showConfirmation(
            Component parent,
            Object message,
            String title,
            int messageType) {

        JButton yesButton = UiTheme.createButton("Yes");
        JButton noButton = UiTheme.linkButton("No");

        JOptionPane optionPane = new JOptionPane(
                message,
                JOptionPane.PLAIN_MESSAGE,
                JOptionPane.DEFAULT_OPTION,
                null,
                new Object[]{yesButton, noButton},
                noButton);

        JDialog dialog = optionPane.createDialog(parent, title);

        // Record which button was clicked and close the dialog
        yesButton.addActionListener(event -> {
            optionPane.setValue(yesButton);
            dialog.dispose();
        });

        noButton.addActionListener(event -> {
            optionPane.setValue(noButton);
            dialog.dispose();
        });

        // Blocks until the dialog is closed
        dialog.setVisible(true);

        return optionPane.getValue() == yesButton
                ? JOptionPane.YES_OPTION
                : JOptionPane.NO_OPTION;
    }

    /**
     * Asks for the percentage increase.
     *
     * @param parent the owner window
     * @return the percentage, or null if the user cancelled
     */
    private static BigDecimal askPercentage(JFrame parent) {
        JTextField field = new JTextField(15);
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        UiTheme.addField(form, "Percentage increase (%)", field);

        // The reader below runs when the user presses the button; invalid values show a message and keep the dialog open
        return askUntilValid(parent, "Salary increase", form, "Preview", () -> {
            BigDecimal percentage = parseAmount(field.getText());
            // Only a positive percentage up to 1000 is accepted
            if (percentage.signum() <= 0
                    || percentage.compareTo(new BigDecimal("1000")) > 0) {
                throw new IllegalArgumentException(
                        "Enter a percentage greater than 0 and no greater than 1000.");
            }
            return percentage;
        }, field);
    }

    // Returns {minimum, maximum}, or null if cancelled.
    /** Returns {minimum, maximum}, or null if cancelled. */
    /**
     * Asks for the lower and upper salary limits.
     *
     * @param parent the owner window
     * @return an array {minimum, maximum}, or null if the user cancelled
     */
    private static BigDecimal[] askRange(JFrame parent) {
        JTextField minimumField = new JTextField(20);
        JTextField maximumField = new JTextField(20);

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        UiTheme.addField(form, "Minimum current salary ($)", minimumField);
        UiTheme.addField(form, "Maximum current salary ($)", maximumField);

        return askUntilValid(parent, "Salary range", form, "Find employees", () -> {
            BigDecimal minimum = parseAmount(minimumField.getText());
            BigDecimal maximum = parseAmount(maximumField.getText());
            // Maximum may not be smaller than minimum
            if (maximum.compareTo(minimum) < 0) {
                throw new IllegalArgumentException(
                        "The maximum salary must be at least the minimum salary.");
            }
            return new BigDecimal[]{minimum, maximum};
        }, minimumField, maximumField);
    }

    /**
     * Converts text to a non-negative money amount rounded to cents. Commas are allowed (50,000).
     *
     * @param text what the user typed
     * @return the amount with two decimal places
     * @throws IllegalArgumentException if the text is not a valid non-negative number
     */
    private static BigDecimal parseAmount(String text) {
        try {
            BigDecimal amount = new BigDecimal(text.strip().replace(",", ""));
            if (amount.signum() >= 0) {
                return amount.setScale(2, RoundingMode.HALF_UP);
            }
        } catch (NumberFormatException ignored) {
            // Falls through to the exception below
            // reported below
        }
        throw new IllegalArgumentException("Enter a valid non-negative number.");
    }

    // Shows a form until the reader accepts it or the user cancels (returns null).
    /** Shows a form until the reader accepts it or the user cancels (returns null). */
    /**
     * Generic "ask until valid" dialog. Invalid input shows an error and keeps the dialog open,
     * so the user does not have to start over.
     *
     * @param parent the owner window
     * @param title the dialog title
     * @param form the panel with the input fields
     * @param submitText the label of the confirm button
     * @param reader code that reads and validates the fields; throws IllegalArgumentException for bad input
     * @param fields text fields that should trigger the confirm button when Enter is pressed
     * @param <T> the type of value the reader produces
     * @return the accepted value, or null if cancelled
     */
    private static <T> T askUntilValid(JFrame parent, String title, JPanel form,
            String submitText, Supplier<T> reader, JTextField... fields) {
        JButton submit = UiTheme.createButton(submitText);
        JButton cancel = UiTheme.linkButton("Cancel");
        JOptionPane pane = new JOptionPane(form, JOptionPane.PLAIN_MESSAGE,
                JOptionPane.DEFAULT_OPTION, null, new Object[]{submit, cancel}, submit);
        JDialog dialog = pane.createDialog(parent, title);
        // A one-element list is used to carry the result out of the lambda
        List<T> accepted = new ArrayList<>(1);

        submit.addActionListener(event -> {
            try {
                accepted.add(reader.get());
                dialog.dispose();
            } catch (IllegalArgumentException e) {
                // Validation message, dialog stays open
                showError(dialog, e.getMessage());
            }
        });
        cancel.addActionListener(event -> dialog.dispose());
        for (JTextField field : fields) {
            // Enter in any field presses the confirm button
            field.addActionListener(event -> submit.doClick());
        }

        dialog.setVisible(true);
        return accepted.isEmpty() ? null : accepted.get(0);
    }

    // Runs database work off the UI thread behind a "please wait" dialog.
    /** Runs database work off the UI thread behind a "please wait" dialog. */
    /**
     * Runs a task on a background thread while a modal "please wait" dialog is shown,
     * and returns its result.
     *
     * @param parent the owner window
     * @param task the work to perform
     * @param <T> the result type
     * @return the task's result
     * @throws Exception whatever the task threw (wrapped by the worker)
     */
    private static <T> T await(JFrame parent, Callable<T> task) throws Exception {
        // Modal dialog with a progress bar that cannot be closed by the user
        JDialog busy = new JDialog(parent, "Salary management", true);
        busy.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);

        JProgressBar bar = new JProgressBar();
        bar.setIndeterminate(true);
        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));
        content.add(new JLabel("Working, please wait..."), BorderLayout.NORTH);
        content.add(bar, BorderLayout.CENTER);
        busy.setContentPane(content);
        busy.pack();
        busy.setLocationRelativeTo(parent);

        // Worker runs the task and closes the dialog when finished
        SwingWorker<T, Void> worker = new SwingWorker<>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                busy.dispose();
            }
        };
        worker.execute();
        // setVisible(true) blocks until the worker disposes the dialog; get() then returns the result or throws the failure
        busy.setVisible(true);
        return worker.get();
    }

    /**
     * Logs a technical failure and shows a friendly error message.
     *
     * @param parent the owner window
     * @param message what went wrong
     * @param failure the exception, printed for developers
     */
    private static void showFailure(JFrame parent, String message, Exception failure) {
        failure.printStackTrace();
        showError(parent, message + "\nCheck your database connection and try again.");
    }

    /**
     * Complete "increase salaries" workflow: range, preview, percentage, confirmation, save.
     * The user can cancel at every step and nothing is changed until the final confirmation.
     *
     * @param parent the owner window
     */
    private static void increaseSalaries(JFrame parent) {
        // Step 1: ask for the salary range
        BigDecimal[] range = askRange(parent);
        if (range == null) {
            return;
        }
        BigDecimal minimum = range[0];
        BigDecimal maximum = range[1];

        // Step 2: look up the employees in that range (preview only)
        SalaryAdjustmentDAO dao = new SalaryAdjustmentDAO();
        List<EmployeeSalary> employees;

        try {
            employees = await(parent, () -> dao.findEmployeesInRange(minimum, maximum));
        } catch (Exception e) {
            showFailure(parent, "Could not retrieve employees in that salary range.", e);
            return;
        }

        // Nothing found: tell the user and stop
        if (employees.isEmpty()) {
            JOptionPane.showMessageDialog(
                    parent,
                    "No employees have salaries within that range.",
                    "No matching employees",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        // Step 3: show the list and ask whether to continue
        int proceed = showConfirmation(
                parent,
                employeeList(employees),
                "Employees in salary range (" + employees.size() + ")",
                JOptionPane.QUESTION_MESSAGE);

        if (proceed != JOptionPane.YES_OPTION) {
            return;
        }

        // Step 4: ask for the percentage
        BigDecimal percentage = askPercentage(parent);
        if (percentage == null) {
            return;
        }

        // Step 5: show old and new salaries and ask for the final confirmation
        int confirm = showConfirmation(
                parent,
                increasePreview(employees, percentage),
                "Confirm salary increase",
                JOptionPane.WARNING_MESSAGE);

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        // Step 6: save. The DAO checks that nothing changed since the preview
        try {
            long batchId = await(parent,
                    () -> dao.applyIncrease(minimum, maximum, percentage, employees));

            JOptionPane.showMessageDialog(
                    parent,
                    "Salary increase completed successfully.\n"
                    + "Employees updated: " + employees.size() + "\n"
                    + "History batch: " + batchId,
                    "Salary increase saved",
                    JOptionPane.INFORMATION_MESSAGE);

        } catch (Exception e) {
            showFailure(parent, "The salary increase was not saved.", e);
        }
    }

    /**
     * Workflow to undo the most recent salary increase. Shows what will be reverted and asks for confirmation first.
     *
     * @param parent the owner window
     */
    private static void revertRecentIncrease(JFrame parent) {
        SalaryAdjustmentDAO dao = new SalaryAdjustmentDAO();

        try {
            // Find the newest batch that has not been reverted
            BatchSummary batch = await(parent, dao::findMostRecentReversibleIncrease);

            if (batch == null) {
                JOptionPane.showMessageDialog(
                        parent,
                        "There are no unreverted salary increases to undo.",
                        "No salary increase found",
                        JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            // Summary of the batch so the user knows exactly what will be undone
            String message = """
                    Revert the most recent salary increase?

                    History batch: %d
                    Date: %s
                    Salary range: %s to %s
                    Increase: %s%%
                    Employees affected: %d

                    This restores each employee's exact salary from before this increase.
                    """.formatted(
                    batch.batchId(),
                    batch.createdAt(),
                    batch.minimumSalary(),
                    batch.maximumSalary(),
                    batch.percentage(),
                    batch.employeeCount());

            // Ask for confirmation, then revert in the background
            int confirm = showConfirmation(
                    parent,
                    message,
                    "Confirm salary increase reversal",
                    JOptionPane.WARNING_MESSAGE);

            if (confirm != JOptionPane.YES_OPTION) {
                return;
            }

            boolean reverted = await(parent, () -> dao.revertMostRecentIncrease(batch.batchId()));

            if (reverted) {
                JOptionPane.showMessageDialog(
                        parent,
                        "The salary increase was successfully reverted for "
                        + batch.employeeCount() + " employees.",
                        "Salary increase reverted",
                        JOptionPane.INFORMATION_MESSAGE);
            } else {
                showError(parent, "That salary increase was already reverted or is no longer available.");
            }

        } catch (Exception e) {
            showFailure(parent, "The salary increase could not be reverted.", e);
        }
    }

    /**
     * Builds the first preview: a table of the employees and their current salaries.
     *
     * @param employees the employees in range
     * @return the panel to show in the confirmation dialog
     */
    private static JPanel employeeList(List<EmployeeSalary> employees) {
        // Convert each employee into a table row
        Object[][] rows = employees.stream()
                .map(e -> new Object[]{e.fullName(), e.employeeId(), money(e.salary())})
                .toArray(Object[][]::new);
        return results(
                Tables.create(new String[]{"Employee", "Employee ID", "Current salary"},
                        rows, 640, 300, 2),
                "Would you like to increase the salaries of these employees?");
    }

    /**
     * Builds the second preview: current and new salary side by side.
     *
     * @param employees the employees in range
     * @param percentage the raise that would be applied
     * @return the panel to show in the confirmation dialog
     */
    private static JPanel increasePreview(
            List<EmployeeSalary> employees,
            BigDecimal percentage) {
        Object[][] rows = employees.stream()
                .map(e -> new Object[]{e.fullName(), e.employeeId(), money(e.salary()),
                        money(e.salaryAfter(percentage))})
                .toArray(Object[][]::new);
        return results(
                Tables.create(new String[]{"Employee", "Employee ID", "Current salary", "New salary"},
                        rows, 700, 320, 2, 3),
                "Apply a " + percentage + "% increase and save?");
    }

    /**
     * Combines a table and a question into one panel.
     *
     * @param table the table to show
     * @param question the question shown below the table
     * @return the panel
     */
    private static JPanel results(JScrollPane table, String question) {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.add(table, BorderLayout.CENTER);
        JLabel label = new JLabel(question);
        label.setFont(UiTheme.BOLD_FONT);
        panel.add(label, BorderLayout.SOUTH);
        return panel;
    }

    /**
     * Formats an amount as US currency.
     *
     * @param amount the amount
     * @return the formatted text, for example "$52,000.00"
     */
    private static String money(BigDecimal amount) {
        return NumberFormat.getCurrencyInstance(Locale.US).format(amount);
    }

    /**
     * Shows an error dialog with the window title "Salary management".
     *
     * @param parent the component the dialog belongs to
     * @param message the text to display
     */
    private static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(
                parent,
                message,
                "Salary management",
                JOptionPane.ERROR_MESSAGE);
    }
}