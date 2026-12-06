package reports;

import database.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * MySQL implementation of ReportRepository.
 *
 * Holds all report SQL and converts result rows into the record types defined by
 * the interface. A single generic query helper removes the repetitive JDBC code
 * (open connection, bind parameters, map rows, close resources).
 */
public final class MySqlReportRepository implements ReportRepository {
    // Reusable monthly-pay query template. The placeholders are filled in by formatted():
    // %1$s = group ID column, %2$s = assignment table, %3$s = lookup table, %4$s = name column.
    // The same SQL therefore serves both "by job title" and "by division".
    // Employees with more than one assignment are shown as "Multiple assignments" so their pay is not counted twice;
    // employees with none are shown as "Unassigned".
    private static final String MONTHLY_PAY = """
            WITH assignments AS (
                SELECT empID, COUNT(DISTINCT %1$s) AS assignment_count, MIN(%1$s) AS group_id
                FROM %2$s GROUP BY empID
            ), monthly_pay AS (
                SELECT CASE WHEN a.assignment_count = 1 THEN a.group_id END AS group_id,
                       CASE WHEN a.assignment_count > 1 THEN 'Multiple assignments'
                            WHEN g.%1$s IS NULL THEN 'Unassigned'
                            ELSE g.%4$s END AS group_name,
                       p.earnings
                FROM payroll p
                LEFT JOIN assignments a ON p.empID = a.empID
                LEFT JOIN %3$s g ON a.group_id = g.%1$s AND a.assignment_count = 1
                WHERE p.pay_date >= ? AND p.pay_date < ?
            )
            SELECT group_name, SUM(earnings) AS gross_pay
            FROM monthly_pay GROUP BY group_id, group_name ORDER BY group_name, group_id
            """;

    // Pay history: newest pay date first; each column of the payroll table is mapped to one field of PayStatement
    @Override
    public List<PayStatement> payHistory(int employeeId) throws SQLException {
        return query("""
                SELECT pay_date, earnings, fed_tax, fed_med, fed_SS, state_tax, retire_401k, health_care
                FROM payroll WHERE empID = ? ORDER BY pay_date DESC, payID DESC
                """, row -> new PayStatement(row.getObject("pay_date", LocalDate.class),
                row.getBigDecimal("earnings"), row.getBigDecimal("fed_tax"), row.getBigDecimal("fed_med"),
                row.getBigDecimal("fed_SS"), row.getBigDecimal("state_tax"),
                row.getBigDecimal("retire_401k"), row.getBigDecimal("health_care")), employeeId);
    }

    // Fill the template with the job-title tables and delegate to the shared monthly query
    @Override
    public List<PayTotal> monthlyPayByTitle(YearMonth month) throws SQLException {
        return monthlyPay(month, MONTHLY_PAY.formatted("job_titleID", "employee_job_titles", "job_titles", "job_title"));
    }

    // Fill the template with the division tables and delegate to the shared monthly query
    @Override
    public List<PayTotal> monthlyPayByDivision(YearMonth month) throws SQLException {
        return monthlyPay(month, MONTHLY_PAY.formatted("divID", "employee_division", "division", "Name"));
    }

    /**
     * Runs the monthly pay query for a month.
     *
     * @param month the month to total
     * @param sql the query template already filled in for job title or division
     * @return the totals per group
     * @throws SQLException if the query fails
     */
    private List<PayTotal> monthlyPay(YearMonth month, String sql) throws SQLException {
        // The date range is [first day of month, first day of next month) so every pay date in the month is included
        return query(sql, row -> new PayTotal(row.getString("group_name"), row.getBigDecimal("gross_pay")),
                month.atDay(1), month.plusMonths(1).atDay(1));
    }

    // New hires: job titles and divisions are collapsed into comma-separated text so each employee appears once
    @Override
    public List<NewHire> newHires(LocalDate start, LocalDate end) throws SQLException {
        // end + 1 day (passed below) makes the inclusive end date work with the "< ?" comparison
        return query("""
                SELECT e.Fname, e.Lname,
                       COALESCE(GROUP_CONCAT(DISTINCT j.job_title ORDER BY j.job_title SEPARATOR ', '), 'Unassigned') AS job_title,
                       COALESCE(GROUP_CONCAT(DISTINCT d.Name ORDER BY d.Name SEPARATOR ', '), 'Unassigned') AS division,
                       e.HireDate
                FROM employees e
                LEFT JOIN employee_job_titles ejt ON e.empID = ejt.empID
                LEFT JOIN job_titles j ON ejt.job_titleID = j.job_titleID
                LEFT JOIN employee_division ed ON e.empID = ed.empID
                LEFT JOIN division d ON ed.divID = d.divID
                WHERE e.HireDate >= ? AND e.HireDate < ?
                GROUP BY e.empID, e.Fname, e.Lname, e.HireDate
                ORDER BY e.HireDate DESC, e.Lname, e.Fname, e.empID
                """, row -> new NewHire(
                row.getString("Fname"),
                row.getString("Lname"),
                row.getString("job_title"),
                row.getString("division"),
                row.getObject("HireDate", LocalDate.class)), start, end.plusDays(1));
    }

    // Employees by title: an employee with no title appears under "Unassigned"; DISTINCT avoids duplicates
    @Override
    public List<TitleMember> employeesByTitle() throws SQLException {
        return query("""
                SELECT DISTINCT j.job_titleID, COALESCE(j.job_title, 'Unassigned') AS title,
                                e.empID, e.Fname, e.Lname
                FROM employees e
                LEFT JOIN employee_job_titles a ON e.empID = a.empID
                LEFT JOIN job_titles j ON a.job_titleID = j.job_titleID
                ORDER BY title, j.job_titleID, e.Lname, e.Fname, e.empID
                """, row -> new TitleMember(row.getObject("job_titleID", Integer.class), row.getString("title"),
                row.getInt("empID"), row.getString("Fname"), row.getString("Lname")));
    }

    /**
     * Generic query helper: runs any SELECT, binds the parameters in order and converts
     * every row with the supplied mapper.
     *
     * @param sql the SQL text with ? placeholders
     * @param mapper converts one result row into an object
     * @param parameters values for the placeholders, in order
     * @param <T> the type of object produced for each row
     * @return the mapped rows
     * @throws SQLException if the query fails
     */
    private <T> List<T> query(String sql, RowMapper<T> mapper, Object... parameters) throws SQLException {
        List<T> results = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            // Bind parameters by position (JDBC counts from 1)
            for (int i = 0; i < parameters.length; i++) {
                statement.setObject(i + 1, parameters[i]);
            }
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    results.add(mapper.map(rows));
                }
            }
        }
        return results;
    }

    /**
     * Callback that turns the current row of a ResultSet into an object.
     * Needed because standard functional interfaces cannot throw SQLException.
     *
     * @param <T> the type to create
     */
    @FunctionalInterface
    private interface RowMapper<T> {
        T map(ResultSet row) throws SQLException;
    }
}
