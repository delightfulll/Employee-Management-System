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

/**
 * Data Access Object for bulk salary increases.
 *
 * Supports a three-step workflow used by SalaryAdjustmentWindow: (1) preview the
 * employees inside a salary range, (2) apply a percentage increase to exactly those
 * employees, and (3) undo the most recent increase. Every increase is recorded in
 * history tables (batches and items) so it can be audited and reversed. All writes run
 * in a single transaction so a salary run is applied completely or not at all.
 */
public final class SalaryAdjustmentDAO {

    /**
     * Lightweight view of an employee used for salary work.
     *
     * @param employeeId the employee's ID
     * @param firstName first name
     * @param lastName last name
     * @param salary current salary
     */
    public record EmployeeSalary(int employeeId, String firstName, String lastName,
                                 BigDecimal salary) {
        /**
         * Returns the employee's full name.
         *
         * @return "first last"
         */
        public String fullName() {
            return firstName + " " + lastName;
        }

        /**
         * Calculates what the salary would be after a percentage raise.
         * Example: 10 percent turns 50,000.00 into 55,000.00. HALF_UP rounding to two
         * decimal places is used because this is money.
         *
         * @param percentage the raise as a percentage (e.g. 5 for 5 percent)
         * @return the new salary, rounded to cents
         */
        public BigDecimal salaryAfter(BigDecimal percentage) {
            // multiplier = 1 + percentage / 100 (eight decimal places keep intermediate precision)
            BigDecimal multiplier = BigDecimal.ONE.add(
                    percentage.divide(new BigDecimal("100"), 8, RoundingMode.HALF_UP));
            return salary.multiply(multiplier).setScale(2, RoundingMode.HALF_UP);
        }
    }

    /**
     * Summary of one salary-increase batch shown to the user before it is undone.
     *
     * @param batchId the batch's unique ID
     * @param createdAt when the increase was applied
     * @param percentage the percentage raise that was applied
     * @param employeeCount how many employees were changed
     * @param minimumSalary lower bound of the salary range used
     * @param maximumSalary upper bound of the salary range used
     */
    public record BatchSummary(long batchId, Timestamp createdAt,
                               BigDecimal percentage, int employeeCount,
                               BigDecimal minimumSalary, BigDecimal maximumSalary) {
    }

    /**
     * Finds all employees whose salary is within a range (inclusive). This is the
     * read-only "preview" step; nothing is changed.
     *
     * @param minimumSalary lowest salary to include
     * @param maximumSalary highest salary to include
     * @return matching employees ordered by salary
     * @throws SQLException if the query fails
     * @throws IllegalArgumentException if the range is invalid
     */
    public List<EmployeeSalary> findEmployeesInRange(
            BigDecimal minimumSalary, BigDecimal maximumSalary) throws SQLException {

        // Reject bad ranges before touching the database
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

    /**
     * Applies a percentage raise to every employee in the salary range.
     * The employees found right now must match the preview the user approved; if
     * anyone was added, removed or had their salary changed in the meantime, nothing is
     * saved and the user is asked to search again.
     *
     * @param minimumSalary lowest salary in the range
     * @param maximumSalary highest salary in the range
     * @param percentage raise percentage (greater than 0, at most 1000)
     * @param previewedEmployees the list the user saw and approved
     * @return the ID of the history batch that was created
     * @throws SQLException if the data changed or a database error occurs
     * @throws IllegalArgumentException if an input is invalid
     */
    public long applyIncrease(BigDecimal minimumSalary, BigDecimal maximumSalary,
                              BigDecimal percentage,
                              List<EmployeeSalary> previewedEmployees) throws SQLException {

        // Validate every input before starting the transaction
        validateRange(minimumSalary, maximumSalary);

        if (percentage == null || percentage.signum() <= 0
                || percentage.compareTo(new BigDecimal("1000")) > 0) {
            throw new IllegalArgumentException(
                    "Enter a percentage greater than 0 and no greater than 1000.");
        }

        if (previewedEmployees == null || previewedEmployees.isEmpty()) {
            throw new IllegalArgumentException("There are no employees to update.");
        }

        // SQL: create the history batch, lock and read the current rows, record each change, then update each salary
        String insertBatch = """
                INSERT INTO salary_increase_batches
                    (minimum_salary, maximum_salary, percentage)
                VALUES (?, ?, ?)
                """;

        // FOR UPDATE locks the selected rows so no one else can change them until this transaction ends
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

        // The salary is updated only if it still equals the value we read (optimistic check against concurrent edits)
        String updateSalary = """
                UPDATE employees
                SET Salary = ?
                WHERE empID = ? AND Salary = ?
                """;

        // Single transaction: all salaries change together or not at all
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                // Re-read the current employees (and lock them)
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

                // Safety check: compare the locked rows with what the user previewed
                if (!sameEmployees(previewedEmployees, currentEmployees)) {
                    throw new SQLException(
                            "The employees or salaries in this range changed after the preview. "
                            + "Please search the range again.");
                }

                // Create the batch record and get its generated ID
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

                // For each employee, store the before/after salary in history and then apply the raise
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

                        // Exactly one row must change; otherwise the salary was modified by someone else
                        if (updateStatement.executeUpdate() != 1) {
                            throw new SQLException(
                                    "An employee salary changed during the update. No changes were saved.");
                        }
                    }
                }

                // All good: make everything permanent
                connection.commit();
                return batchId;

            } catch (SQLException | RuntimeException failure) {
                // On any failure, undo all changes and re-throw
                rollback(connection, failure);
                throw failure;
            }
        }
    }

    /**
     * Finds the newest salary increase that has not yet been reverted.
     *
     * @return a summary of that batch, or null if there is nothing to undo
     * @throws SQLException if the query fails
     */
    public BatchSummary findMostRecentReversibleIncrease() throws SQLException {
        // Join to the items table to count how many employees each batch affected; reverted batches are excluded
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

            // No un-reverted batch exists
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

    /**
     * Reverses a salary increase batch by restoring each employee's previous salary.
     *
     * @param batchId the batch to undo
     * @return true if reverted, false if the batch does not exist or was already reverted
     * @throws SQLException if a salary changed since the increase (to avoid overwriting newer data) or the update fails
     */
    public boolean revertMostRecentIncrease(long batchId) throws SQLException {
        // Lock the batch row so two people cannot revert the same batch at once
        String lockBatch = """
                SELECT batch_id
                FROM salary_increase_batches
                WHERE batch_id = ? AND reverted_at IS NULL
                FOR UPDATE
                """;

        // History rows holding the salary before and after the increase
        String itemsSql = """
                SELECT empID, previous_salary, increased_salary
                FROM salary_increase_items
                WHERE batch_id = ?
                ORDER BY empID
                """;

        // Restore only if the salary still equals the increased value
        String restoreSql = """
                UPDATE employees
                SET Salary = ?
                WHERE empID = ? AND Salary = ?
                """;

        // Stamp the batch as reverted so it cannot be reverted twice
        String markReverted = """
                UPDATE salary_increase_batches
                SET reverted_at = CURRENT_TIMESTAMP
                WHERE batch_id = ? AND reverted_at IS NULL
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                // Step 1: lock the batch; if it is missing or already reverted, there is nothing to do
                try (PreparedStatement statement = connection.prepareStatement(lockBatch)) {
                    statement.setLong(1, batchId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            connection.rollback();
                            return false;
                        }
                    }
                }

                // Step 2: restore each employee's previous salary
                int restored = 0;

                try (PreparedStatement items = connection.prepareStatement(itemsSql);
                     PreparedStatement restore = connection.prepareStatement(restoreSql)) {

                    items.setLong(1, batchId);

                    try (ResultSet result = items.executeQuery()) {
                        while (result.next()) {
                            restore.setBigDecimal(1, result.getBigDecimal("previous_salary"));
                            restore.setInt(2, result.getInt("empID"));
                            restore.setBigDecimal(3, result.getBigDecimal("increased_salary"));

                            // If the current salary is not the increased one, someone changed it since: abort rather than overwrite
                            if (restore.executeUpdate() != 1) {
                                throw new SQLException(
                                        "At least one salary has changed since this increase. "
                                        + "The reversal was cancelled to avoid overwriting a newer salary.");
                            }
                            restored++;
                        }
                    }
                }

                // Nothing was restored, which means the history is empty or corrupted
                if (restored == 0) {
                    throw new SQLException("No salary records were found for this increase.");
                }

                // Step 3: mark the batch as reverted
                try (PreparedStatement statement = connection.prepareStatement(markReverted)) {
                    statement.setLong(1, batchId);

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("This salary increase has already been reverted.");
                    }
                }

                // All restored: commit
                connection.commit();
                return true;

            } catch (SQLException | RuntimeException failure) {
                rollback(connection, failure);
                throw failure;
            }
        }
    }

    /**
     * Checks that two employee lists match exactly (same size, same IDs and same salaries in the same order).
     *
     * @param expected the list the user previewed
     * @param actual the list currently in the database
     * @return true if the lists are identical
     */
    private static boolean sameEmployees(List<EmployeeSalary> expected,
                                         List<EmployeeSalary> actual) {
        if (expected.size() != actual.size()) {
            return false;
        }

        // compareTo is used for salaries because BigDecimal.equals would treat 50.0 and 50.00 as different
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

    /**
     * Validates a salary range.
     *
     * @param minimumSalary lower bound (must be non-null and zero or greater)
     * @param maximumSalary upper bound (must be at least the minimum)
     * @throws IllegalArgumentException if the range is invalid
     */
    private static void validateRange(BigDecimal minimumSalary, BigDecimal maximumSalary) {
        if (minimumSalary == null || maximumSalary == null
                || minimumSalary.signum() < 0
                || maximumSalary.compareTo(minimumSalary) < 0) {
            throw new IllegalArgumentException(
                    "Enter valid salary limits. The minimum must be zero or greater "
                    + "and the maximum must be at least the minimum.");
        }
    }

    /**
     * Rolls back a transaction, attaching any rollback error to the original failure so neither is lost.
     *
     * @param connection the connection to roll back
     * @param failure the exception that caused the rollback
     */
    private static void rollback(Connection connection, Throwable failure) {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            failure.addSuppressed(rollbackFailure);
        }
    }
}
