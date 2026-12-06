package reports;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Abstraction for reading report data (Repository pattern).
 *
 * Report menus and screens depend on this interface instead of on SQL or JDBC, so
 * the data source can be swapped (for example for a test double) without changing
 * any report code. MySqlReportRepository is the production implementation.
 */
public interface ReportRepository {
    /**
     * Pay statements for a single employee, newest first.
     *
     * @param employeeId the employee's ID
     * @return the employee's pay statements
     * @throws SQLException if the query fails
     */
    List<PayStatement> payHistory(int employeeId) throws SQLException;
    /**
     * Total gross pay for one calendar month, grouped by job title.
     *
     * @param month the month to total
     * @return one total per job title
     * @throws SQLException if the query fails
     */
    List<PayTotal> monthlyPayByTitle(YearMonth month) throws SQLException;
    /**
     * Total gross pay for one calendar month, grouped by division.
     *
     * @param month the month to total
     * @return one total per division
     * @throws SQLException if the query fails
     */
    List<PayTotal> monthlyPayByDivision(YearMonth month) throws SQLException;
    /**
     * Employees hired within a date range.
     *
     * @param start first hire date to include
     * @param end last hire date to include
     * @return the new hires, newest first
     * @throws SQLException if the query fails
     */
    List<NewHire> newHires(LocalDate start, LocalDate end) throws SQLException;
    /**
     * Every employee listed under their job title.
     *
     * @return rows ordered by job title
     * @throws SQLException if the query fails
     */
    List<TitleMember> employeesByTitle() throws SQLException;

    /**
     * One pay statement (one pay date) with its deductions.
     *
     * @param date pay date
     * @param earnings gross pay
     * @param federalTax federal income tax withheld
     * @param medicare Medicare tax withheld
     * @param socialSecurity Social Security tax withheld
     * @param stateTax state tax withheld
     * @param retirement 401(k) contribution
     * @param healthCare health-care deduction
     */
    record PayStatement(LocalDate date, BigDecimal earnings, BigDecimal federalTax,
                        BigDecimal medicare, BigDecimal socialSecurity, BigDecimal stateTax,
                        BigDecimal retirement, BigDecimal healthCare) { }

    /**
     * A total gross pay figure for one group (a job title or a division).
     *
     * @param group the group's name
     * @param grossPay total gross pay for that group
     */
    record PayTotal(String group, BigDecimal grossPay) { }

    /**
     * A recently hired employee.
     *
     * @param firstName first name
     * @param lastName last name
     * @param jobTitle job title(s)
     * @param division division(s)
     * @param hireDate date of hire
     */
    record NewHire(String firstName, String lastName, String jobTitle, String division, LocalDate hireDate) { }

    /**
     * An employee listed under a job title.
     *
     * @param titleId job title ID (null when unassigned)
     * @param title job title text
     * @param employeeId the employee's ID
     * @param firstName first name
     * @param lastName last name
     */
    record TitleMember(Integer titleId, String title, int employeeId, String firstName, String lastName) { }
}
