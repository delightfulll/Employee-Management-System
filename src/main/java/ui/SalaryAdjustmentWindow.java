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

public final class SalaryAdjustmentWindow {

    private SalaryAdjustmentWindow() {
    }

    public static void open(JFrame parent, AccountSession session) {
        if (session == null || session.role() != Role.HR_ADMIN) {
            JOptionPane.showMessageDialog(
                    parent,
                    "Only HR administrators can manage salary increases.",
                    "Access restricted",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        JButton increaseButton = UiTheme.menuButton(
                "Increase salaries by range",
                "Raise pay for employees within a salary range",
                NavIcon.Kind.MONEY);
        JButton revertButton = UiTheme.menuButton(
                "Revert recent salary increase",
                "Undo the latest increase",
                NavIcon.Kind.UNDO);
        JButton cancelButton = UiTheme.linkButton("Cancel");

        JPanel choices = new JPanel(new GridLayout(0, 1, 0, 10));
        choices.add(increaseButton);
        choices.add(revertButton);

        JOptionPane optionPane = new JOptionPane(
                new Object[]{"Choose a salary adjustment action.", choices},
                JOptionPane.PLAIN_MESSAGE,
                JOptionPane.DEFAULT_OPTION,
                null,
                new Object[]{cancelButton},
                cancelButton);

        JDialog dialog = optionPane.createDialog(parent, "Salary management");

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

        yesButton.addActionListener(event -> {
            optionPane.setValue(yesButton);
            dialog.dispose();
        });

        noButton.addActionListener(event -> {
            optionPane.setValue(noButton);
            dialog.dispose();
        });

        dialog.setVisible(true);

        return optionPane.getValue() == yesButton
                ? JOptionPane.YES_OPTION
                : JOptionPane.NO_OPTION;
    }

    private static BigDecimal askPercentage(JFrame parent) {
        JTextField field = new JTextField(15);
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        UiTheme.addField(form, "Percentage increase (%)", field);

        return askUntilValid(parent, "Salary increase", form, "Preview", () -> {
            BigDecimal percentage = parseAmount(field.getText());
            if (percentage.signum() <= 0
                    || percentage.compareTo(new BigDecimal("1000")) > 0) {
                throw new IllegalArgumentException(
                        "Enter a percentage greater than 0 and no greater than 1000.");
            }
            return percentage;
        }, field);
    }

    /** Returns {minimum, maximum}, or null if cancelled. */
    private static BigDecimal[] askRange(JFrame parent) {
        JTextField minimumField = new JTextField(20);
        JTextField maximumField = new JTextField(20);

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        UiTheme.addField(form, "Minimum current salary ($)", minimumField);
        UiTheme.addField(form, "Maximum current salary ($)", maximumField);

        return askUntilValid(parent, "Salary range", form, "Find employees", () -> {
            BigDecimal minimum = parseAmount(minimumField.getText());
            BigDecimal maximum = parseAmount(maximumField.getText());
            if (maximum.compareTo(minimum) < 0) {
                throw new IllegalArgumentException(
                        "The maximum salary must be at least the minimum salary.");
            }
            return new BigDecimal[]{minimum, maximum};
        }, minimumField, maximumField);
    }

    private static BigDecimal parseAmount(String text) {
        try {
            BigDecimal amount = new BigDecimal(text.strip().replace(",", ""));
            if (amount.signum() >= 0) {
                return amount.setScale(2, RoundingMode.HALF_UP);
            }
        } catch (NumberFormatException ignored) {
            // reported below
        }
        throw new IllegalArgumentException("Enter a valid non-negative number.");
    }

    /** Shows a form until the reader accepts it or the user cancels (returns null). */
    private static <T> T askUntilValid(JFrame parent, String title, JPanel form,
            String submitText, Supplier<T> reader, JTextField... fields) {
        JButton submit = UiTheme.createButton(submitText);
        JButton cancel = UiTheme.linkButton("Cancel");
        JOptionPane pane = new JOptionPane(form, JOptionPane.PLAIN_MESSAGE,
                JOptionPane.DEFAULT_OPTION, null, new Object[]{submit, cancel}, submit);
        JDialog dialog = pane.createDialog(parent, title);
        List<T> accepted = new ArrayList<>(1);

        submit.addActionListener(event -> {
            try {
                accepted.add(reader.get());
                dialog.dispose();
            } catch (IllegalArgumentException e) {
                showError(dialog, e.getMessage());
            }
        });
        cancel.addActionListener(event -> dialog.dispose());
        for (JTextField field : fields) {
            field.addActionListener(event -> submit.doClick());
        }

        dialog.setVisible(true);
        return accepted.isEmpty() ? null : accepted.get(0);
    }

    /** Runs database work off the UI thread behind a "please wait" dialog. */
    private static <T> T await(JFrame parent, Callable<T> task) throws Exception {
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
        busy.setVisible(true);
        return worker.get();
    }

    private static void showFailure(JFrame parent, String message, Exception failure) {
        failure.printStackTrace();
        showError(parent, message + "\nCheck your database connection and try again.");
    }

    private static void increaseSalaries(JFrame parent) {
        BigDecimal[] range = askRange(parent);
        if (range == null) {
            return;
        }
        BigDecimal minimum = range[0];
        BigDecimal maximum = range[1];

        SalaryAdjustmentDAO dao = new SalaryAdjustmentDAO();
        List<EmployeeSalary> employees;

        try {
            employees = await(parent, () -> dao.findEmployeesInRange(minimum, maximum));
        } catch (Exception e) {
            showFailure(parent, "Could not retrieve employees in that salary range.", e);
            return;
        }

        if (employees.isEmpty()) {
            JOptionPane.showMessageDialog(
                    parent,
                    "No employees have salaries within that range.",
                    "No matching employees",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int proceed = showConfirmation(
                parent,
                employeeList(employees),
                "Employees in salary range (" + employees.size() + ")",
                JOptionPane.QUESTION_MESSAGE);

        if (proceed != JOptionPane.YES_OPTION) {
            return;
        }

        BigDecimal percentage = askPercentage(parent);
        if (percentage == null) {
            return;
        }

        int confirm = showConfirmation(
                parent,
                increasePreview(employees, percentage),
                "Confirm salary increase",
                JOptionPane.WARNING_MESSAGE);

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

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

    private static void revertRecentIncrease(JFrame parent) {
        SalaryAdjustmentDAO dao = new SalaryAdjustmentDAO();

        try {
            BatchSummary batch = await(parent, dao::findMostRecentReversibleIncrease);

            if (batch == null) {
                JOptionPane.showMessageDialog(
                        parent,
                        "There are no unreverted salary increases to undo.",
                        "No salary increase found",
                        JOptionPane.INFORMATION_MESSAGE);
                return;
            }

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

    private static JPanel employeeList(List<EmployeeSalary> employees) {
        Object[][] rows = employees.stream()
                .map(e -> new Object[]{e.fullName(), e.employeeId(), money(e.salary())})
                .toArray(Object[][]::new);
        return results(
                Tables.create(new String[]{"Employee", "Employee ID", "Current salary"},
                        rows, 640, 300, 2),
                "Would you like to increase the salaries of these employees?");
    }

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

    private static JPanel results(JScrollPane table, String question) {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.add(table, BorderLayout.CENTER);
        JLabel label = new JLabel(question);
        label.setFont(UiTheme.BOLD_FONT);
        panel.add(label, BorderLayout.SOUTH);
        return panel;
    }

    private static String money(BigDecimal amount) {
        return NumberFormat.getCurrencyInstance(Locale.US).format(amount);
    }

    private static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(
                parent,
                message,
                "Salary management",
                JOptionPane.ERROR_MESSAGE);
    }
}