
package ui;

import auth.AccountSession;
import auth.AccountSession.Role;
import dao.SalaryAdjustmentDAO;
import dao.SalaryAdjustmentDAO.BatchSummary;
import dao.SalaryAdjustmentDAO.EmployeeSalary;

import javax.swing.*;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.List;

public final class SalaryAdjustmentWindow {

    private static final Color ACCENT = new Color(48, 72, 110);
    private static final Color WHITE = Color.WHITE;
    private static final Font BUTTON_FONT = new Font("Avenir Next", Font.BOLD, 14);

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

        JButton increaseButton = createButton("Increase salaries by range");
        JButton revertButton = createButton("Revert recent salary increase");
        JButton cancelButton = createButton("Cancel");

        JOptionPane optionPane = new JOptionPane(
                "Choose a salary adjustment action.",
                JOptionPane.PLAIN_MESSAGE,
                JOptionPane.DEFAULT_OPTION,
                null,
                new Object[]{increaseButton, revertButton, cancelButton},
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

    private static JButton createButton(String text) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g2 = (Graphics2D) graphics.create();

                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);

                g2.setColor(getBackground());
                g2.fillRoundRect(
                        0, 0, getWidth(), getHeight(), 18, 18);

                g2.dispose();
                super.paintComponent(graphics);
            }
        };

        button.setFont(BUTTON_FONT);
        button.setForeground(WHITE);
        button.setBackground(ACCENT);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));

        return button;
    }

    private static int showConfirmation(
            Component parent,
            Object message,
            String title,
            int messageType) {

        JButton yesButton = createButton("Yes");
        JButton noButton = createButton("No");

        JOptionPane optionPane = new JOptionPane(
                message,
                messageType,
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

    private static BigDecimal askAmount(JFrame parent, String prompt) {
        JTextField amountField = new JTextField(15);

        JButton submitButton = createButton("Submit");
        JButton cancelButton = createButton("Cancel");

        JOptionPane optionPane = new JOptionPane(
                prompt,
                JOptionPane.QUESTION_MESSAGE,
                JOptionPane.DEFAULT_OPTION,
                null,
                new Object[]{submitButton, cancelButton},
                submitButton);

        JPanel inputPanel = new JPanel();
        inputPanel.add(amountField);

        optionPane.setMessage(new Object[]{prompt, inputPanel});

        JDialog dialog = optionPane.createDialog(parent, "Salary management");

        submitButton.addActionListener(event -> {
            optionPane.setValue(submitButton);
            dialog.dispose();
        });

        cancelButton.addActionListener(event -> {
            optionPane.setValue(cancelButton);
            dialog.dispose();
        });

        amountField.addActionListener(event -> submitButton.doClick());

        dialog.setVisible(true);

        if (optionPane.getValue() != submitButton) {
            return null;
        }

        try {
            BigDecimal amount = new BigDecimal(amountField.getText().strip());

            if (amount.signum() < 0) {
                throw new NumberFormatException();
            }

            return amount.setScale(2, RoundingMode.HALF_UP);

        } catch (NumberFormatException e) {
            showError(parent, "Enter a valid non-negative number.");
            return null;
        }
    }

    private static void increaseSalaries(JFrame parent) {
        BigDecimal minimum = askAmount(parent, "Enter the minimum current salary:");
        if (minimum == null) {
            return;
        }

        BigDecimal maximum = askAmount(parent, "Enter the maximum current salary:");
        if (maximum == null) {
            return;
        }

        if (maximum.compareTo(minimum) < 0) {
            showError(parent, "The maximum salary must be at least the minimum salary.");
            return;
        }

        SalaryAdjustmentDAO dao = new SalaryAdjustmentDAO();
        List<EmployeeSalary> employees;

        try {
            employees = dao.findEmployeesInRange(minimum, maximum);
        } catch (SQLException | RuntimeException e) {
            showError(parent, "Could not retrieve employees in that salary range:\n" + e.getMessage());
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

        JTextArea employeeOutput = new JTextArea(employeeList(employees), 16, 60);
        employeeOutput.setEditable(false);
        employeeOutput.setCaretPosition(0);

        int proceed = showConfirmation(
                parent,
                new JScrollPane(employeeOutput),
                "Employees in salary range (" + employees.size() + ")",
                JOptionPane.QUESTION_MESSAGE);

        if (proceed != JOptionPane.YES_OPTION) {
            return;
        }

        BigDecimal percentage = askAmount(
                parent, "What percentage increase would you like to apply?");
        if (percentage == null) {
            return;
        }

        if (percentage.signum() <= 0
                || percentage.compareTo(new BigDecimal("1000")) > 0) {
            showError(parent, "Enter a percentage greater than 0 and no greater than 1000.");
            return;
        }

        JTextArea previewOutput = new JTextArea(
                increasePreview(employees, percentage), 18, 65);
        previewOutput.setEditable(false);
        previewOutput.setCaretPosition(0);

        int confirm = showConfirmation(
                parent,
                new JScrollPane(previewOutput),
                "Confirm salary increase",
                JOptionPane.WARNING_MESSAGE);

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            long batchId = dao.applyIncrease(minimum, maximum, percentage, employees);

            JOptionPane.showMessageDialog(
                    parent,
                    "Salary increase completed successfully.\n"
                    + "Employees updated: " + employees.size() + "\n"
                    + "History batch: " + batchId,
                    "Salary increase saved",
                    JOptionPane.INFORMATION_MESSAGE);

        } catch (SQLException | RuntimeException e) {
            showError(parent, "The salary increase was not saved:\n" + e.getMessage());
        }
    }

    private static void revertRecentIncrease(JFrame parent) {
        SalaryAdjustmentDAO dao = new SalaryAdjustmentDAO();

        try {
            BatchSummary batch = dao.findMostRecentReversibleIncrease();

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

            boolean reverted = dao.revertMostRecentIncrease(batch.batchId());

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

        } catch (SQLException | RuntimeException e) {
            showError(parent, "The salary increase could not be reverted:\n" + e.getMessage());
        }
    }

    private static String employeeList(List<EmployeeSalary> employees) {
        StringBuilder output = new StringBuilder();
        output.append("Employee ID | Employee | Current salary\n");
        output.append("--------------------------------------------------\n");

        for (EmployeeSalary employee : employees) {
            output.append(employee.employeeId())
                    .append(" | ")
                    .append(employee.fullName())
                    .append(" | $")
                    .append(employee.salary())
                    .append('\n');
        }

        output.append("\nWould you like to increase the salaries of these employees?");
        return output.toString();
    }

    private static String increasePreview(
            List<EmployeeSalary> employees,
            BigDecimal percentage) {

        StringBuilder output = new StringBuilder();
        output.append("Percentage increase: ").append(percentage).append("%\n\n");
        output.append("Employee ID | Employee | Current salary | New salary\n");
        output.append("----------------------------------------------------------------\n");

        for (EmployeeSalary employee : employees) {
            output.append(employee.employeeId())
                    .append(" | ")
                    .append(employee.fullName())
                    .append(" | $")
                    .append(employee.salary())
                    .append(" | $")
                    .append(employee.salaryAfter(percentage))
                    .append('\n');
        }

        output.append("\nSave this salary increase?");
        return output.toString();
    }

    private static void showError(JFrame parent, String message) {
        JOptionPane.showMessageDialog(
                parent,
                message,
                "Salary management",
                JOptionPane.ERROR_MESSAGE);
    }
}
