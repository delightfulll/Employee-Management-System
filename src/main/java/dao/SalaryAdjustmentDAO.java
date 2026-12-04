package dao;

import database.DatabaseConnection;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public final class SalaryAdjustmentDAO {

    public record EmployeeSalary(int employeeId, String firstName, String lastName,
                                 BigDecimal salary) {
        public String fullName() {
            return firstName + " " + lastName;
        }

        public BigDecimal salaryAfter(BigDecimal percentage) {
            BigDecimal multiplier = BigDecimal.ONE.add(
                    percentage.divide(new BigDecimal("100"), 8, RoundingMode.HALF_UP));
            return salary.multiply(multiplier).setScale(2, RoundingMode.HALF_UP);
        }
    }

    public record BatchSummary(long batchId, Timestamp createdAt,
                               BigDecimal percentage, int employeeCount,
                               BigDecimal minimumSalary, BigDecimal maximumSalary) {
    }

    public List<EmployeeSalary> findEmployeesInRange(
            BigDecimal minimumSalary, BigDecimal maximumSalary) throws SQLException {

        validateRange(minimumSalary, maximumSalary);

        String sql = """
                SELECT empID, Fname, Lname, Salary
                FROM employees
                WHERE Salary >= ? AND Salary <= ?
                ORDER BY Salary, Lname, Fname, empID
                """;

        List<EmployeeSalary> employees = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setBigDecimal(1, minimumSalary);
            statement.setBigDecimal(2, maximumSalary);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    employees.add(new EmployeeSalary(
                            result.getInt("empID"),
                            result.getString("Fname"),
                            result.getString("Lname"),
                            result.getBigDecimal("Salary")));
                }
            }
        }

        return employees;
    }

    public long applyIncrease(BigDecimal minimumSalary, BigDecimal maximumSalary,
                              BigDecimal percentage,
                              List<EmployeeSalary> previewedEmployees) throws SQLException {

        validateRange(minimumSalary, maximumSalary);

        if (percentage == null || percentage.signum() <= 0
                || percentage.compareTo(new BigDecimal("1000")) > 0) {
            throw new IllegalArgumentException(
                    "Enter a percentage greater than 0 and no greater than 1000.");
        }

        if (previewedEmployees == null || previewedEmployees.isEmpty()) {
            throw new IllegalArgumentException("There are no employees to update.");
        }

        String insertBatch = """
                INSERT INTO salary_increase_batches
                    (minimum_salary, maximum_salary, percentage)
                VALUES (?, ?, ?)
                """;

        String selectCurrent = """
                SELECT empID, Fname, Lname, Salary
                FROM employees
                WHERE Salary >= ? AND Salary <= ?
                ORDER BY Salary, Lname, Fname, empID
                FOR UPDATE
                """;

        String insertItem = """
                INSERT INTO salary_increase_items
                    (batch_id, empID, previous_salary, increased_salary)
                VALUES (?, ?, ?, ?)
                """;

        String updateSalary = """
                UPDATE employees
                SET Salary = ?
                WHERE empID = ? AND Salary = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                List<EmployeeSalary> currentEmployees = new ArrayList<>();

                try (PreparedStatement statement = connection.prepareStatement(selectCurrent)) {
                    statement.setBigDecimal(1, minimumSalary);
                    statement.setBigDecimal(2, maximumSalary);

                    try (ResultSet result = statement.executeQuery()) {
                        while (result.next()) {
                            currentEmployees.add(new EmployeeSalary(
                                    result.getInt("empID"),
                                    result.getString("Fname"),
                                    result.getString("Lname"),
                                    result.getBigDecimal("Salary")));
                        }
                    }
                }

                if (!sameEmployees(previewedEmployees, currentEmployees)) {
                    throw new SQLException(
                            "The employees or salaries in this range changed after the preview. "
                            + "Please search the range again.");
                }

                long batchId;

                try (PreparedStatement statement = connection.prepareStatement(
                        insertBatch, Statement.RETURN_GENERATED_KEYS)) {
                    statement.setBigDecimal(1, minimumSalary);
                    statement.setBigDecimal(2, maximumSalary);
                    statement.setBigDecimal(3, percentage);
                    statement.executeUpdate();

                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Could not create salary increase history.");
                        }
                        batchId = keys.getLong(1);
                    }
                }

                try (PreparedStatement itemStatement = connection.prepareStatement(insertItem);
                     PreparedStatement updateStatement = connection.prepareStatement(updateSalary)) {

                    for (EmployeeSalary employee : currentEmployees) {
                        BigDecimal newSalary = employee.salaryAfter(percentage);

                        itemStatement.setLong(1, batchId);
                        itemStatement.setInt(2, employee.employeeId());
                        itemStatement.setBigDecimal(3, employee.salary());
                        itemStatement.setBigDecimal(4, newSalary);
                        itemStatement.executeUpdate();

                        updateStatement.setBigDecimal(1, newSalary);
                        updateStatement.setInt(2, employee.employeeId());
                        updateStatement.setBigDecimal(3, employee.salary());

                        if (updateStatement.executeUpdate() != 1) {
                            throw new SQLException(
                                    "An employee salary changed during the update. No changes were saved.");
                        }
                    }
                }

                connection.commit();
                return batchId;

            } catch (SQLException | RuntimeException failure) {
                rollback(connection, failure);
                throw failure;
            }
        }
    }

    public BatchSummary findMostRecentReversibleIncrease() throws SQLException {
        String sql = """
                SELECT b.batch_id, b.created_at, b.percentage,
                       b.minimum_salary, b.maximum_salary,
                       COUNT(i.item_id) AS employee_count
                FROM salary_increase_batches b
                JOIN salary_increase_items i ON i.batch_id = b.batch_id
                WHERE b.reverted_at IS NULL
                GROUP BY b.batch_id, b.created_at, b.percentage,
                         b.minimum_salary, b.maximum_salary
                ORDER BY b.created_at DESC, b.batch_id DESC
                LIMIT 1
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            if (!result.next()) {
                return null;
            }

            return new BatchSummary(
                    result.getLong("batch_id"),
                    result.getTimestamp("created_at"),
                    result.getBigDecimal("percentage"),
                    result.getInt("employee_count"),
                    result.getBigDecimal("minimum_salary"),
                    result.getBigDecimal("maximum_salary"));
        }
    }

    public boolean revertMostRecentIncrease(long batchId) throws SQLException {
        String lockBatch = """
                SELECT batch_id
                FROM salary_increase_batches
                WHERE batch_id = ? AND reverted_at IS NULL
                FOR UPDATE
                """;

        String itemsSql = """
                SELECT empID, previous_salary, increased_salary
                FROM salary_increase_items
                WHERE batch_id = ?
                ORDER BY empID
                """;

        String restoreSql = """
                UPDATE employees
                SET Salary = ?
                WHERE empID = ? AND Salary = ?
                """;

        String markReverted = """
                UPDATE salary_increase_batches
                SET reverted_at = CURRENT_TIMESTAMP
                WHERE batch_id = ? AND reverted_at IS NULL
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                try (PreparedStatement statement = connection.prepareStatement(lockBatch)) {
                    statement.setLong(1, batchId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            connection.rollback();
                            return false;
                        }
                    }
                }

                int restored = 0;

                try (PreparedStatement items = connection.prepareStatement(itemsSql);
                     PreparedStatement restore = connection.prepareStatement(restoreSql)) {

                    items.setLong(1, batchId);

                    try (ResultSet result = items.executeQuery()) {
                        while (result.next()) {
                            restore.setBigDecimal(1, result.getBigDecimal("previous_salary"));
                            restore.setInt(2, result.getInt("empID"));
                            restore.setBigDecimal(3, result.getBigDecimal("increased_salary"));

                            if (restore.executeUpdate() != 1) {
                                throw new SQLException(
                                        "At least one salary has changed since this increase. "
                                        + "The reversal was cancelled to avoid overwriting a newer salary.");
                            }
                            restored++;
                        }
                    }
                }

                if (restored == 0) {
                    throw new SQLException("No salary records were found for this increase.");
                }

                try (PreparedStatement statement = connection.prepareStatement(markReverted)) {
                    statement.setLong(1, batchId);

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("This salary increase has already been reverted.");
                    }
                }

                connection.commit();
                return true;

            } catch (SQLException | RuntimeException failure) {
                rollback(connection, failure);
                throw failure;
            }
        }
    }

    private static boolean sameEmployees(List<EmployeeSalary> expected,
                                         List<EmployeeSalary> actual) {
        if (expected.size() != actual.size()) {
            return false;
        }

        for (int i = 0; i < expected.size(); i++) {
            EmployeeSalary left = expected.get(i);
            EmployeeSalary right = actual.get(i);

            if (left.employeeId() != right.employeeId()
                    || left.salary().compareTo(right.salary()) != 0) {
                return false;
            }
        }

        return true;
    }

    private static void validateRange(BigDecimal minimumSalary, BigDecimal maximumSalary) {
        if (minimumSalary == null || maximumSalary == null
                || minimumSalary.signum() < 0
                || maximumSalary.compareTo(minimumSalary) < 0) {
            throw new IllegalArgumentException(
                    "Enter valid salary limits. The minimum must be zero or greater "
                    + "and the maximum must be at least the minimum.");
        }
    }

    private static void rollback(Connection connection, Throwable failure) {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            failure.addSuppressed(rollbackFailure);
        }
    }
}
