
package dao;

import database.DatabaseConnection;
import model.Employee;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class EmployeeDAO {

    public Map<Integer, String> getJobTitles() throws SQLException {
        String sql = "SELECT job_titleID, job_title FROM job_titles ORDER BY job_title, job_titleID";
        Map<Integer, String> titles = new LinkedHashMap<>();

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                titles.put(result.getInt("job_titleID"), result.getString("job_title"));
            }
        }
        return titles;
    }

    public int addEmployee(Employee employee, LocalDate dob, int jobTitleID) throws SQLException {
        String employeeSql = "INSERT INTO employees (empID, Fname, Lname, email, HireDate, Salary, SSN) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        String demographicsSql = "INSERT INTO demographics (empID, DOB) VALUES (?, ?)";
        String jobTitleSql = "INSERT INTO employee_job_titles (empID, job_titleID) VALUES (?, ?)";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement employeeStatement = connection.prepareStatement(employeeSql);
                    PreparedStatement demographicsStatement = connection.prepareStatement(demographicsSql);
                    PreparedStatement jobTitleStatement = connection.prepareStatement(jobTitleSql)) {
                employeeStatement.setString(2, employee.getFname());
                employeeStatement.setString(3, employee.getLname());
                employeeStatement.setString(4, employee.getEmail());
                employeeStatement.setDate(5, java.sql.Date.valueOf(employee.getHireDate()));
                employeeStatement.setBigDecimal(6, employee.getSalary());
                employeeStatement.setString(7, employee.getSSN());
                demographicsStatement.setDate(2, java.sql.Date.valueOf(dob));
                jobTitleStatement.setInt(2, jobTitleID);

                for (int attempt = 0; attempt < 20; attempt++) {
                    int employeeID = ThreadLocalRandom.current().nextInt(7, 10_001);
                    employeeStatement.setInt(1, employeeID);
                    try {
                        employeeStatement.executeUpdate();
                    } catch (SQLException failure) {
                        // MySQL error 1062 can also refer to a different unique key.
                        if (failure.getErrorCode() == 1062) {
                            connection.rollback();
                            if (employeeIdExists(connection, employeeID)) {
                                continue;
                            }
                        }
                        throw failure;
                    }

                    demographicsStatement.setInt(1, employeeID);
                    demographicsStatement.executeUpdate();
                    jobTitleStatement.setInt(1, employeeID);
                    jobTitleStatement.executeUpdate();
                    connection.commit();
                    return employeeID;
                }
                throw new SQLException("Could not generate an available employee ID.");
            } catch (SQLException failure) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        }
    }

    private boolean employeeIdExists(Connection connection, int employeeID) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT empID FROM employees WHERE empID = ?")) {
            statement.setInt(1, employeeID);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    public Employee getEmployeeByID(int empID) {

        String sql = "SELECT empID, Fname, Lname, email, HireDate, Salary, SSN "
                + "FROM employees WHERE empID = ?";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, empID);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return new Employee(
                            result.getInt("empID"),
                            result.getString("Fname"),
                            result.getString("Lname"),
                            result.getString("email"),
                            result.getDate("HireDate").toLocalDate(),
                            result.getBigDecimal("Salary"),
                            result.getString("SSN"));
                }
            }

        } catch (SQLException e) {
            System.out.println("Error retrieving employee: " + e.getMessage());
        }

        return null;
    }

    public Employee searchEmployeeByName(String firstName, String lastName) {

        String sql = "SELECT empID, Fname, Lname, email, HireDate, Salary, SSN "
                + "FROM employees WHERE Fname = ? AND Lname = ?";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, firstName);
            statement.setString(2, lastName);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return new Employee(
                            result.getInt("empID"),
                            result.getString("Fname"),
                            result.getString("Lname"),
                            result.getString("email"),
                            result.getDate("HireDate").toLocalDate(),
                            result.getBigDecimal("Salary"),
                            result.getString("SSN"));
                }
            }

        } catch (SQLException e) {
            System.out.println("Error searching employee: " + e.getMessage());
        }

        return null;
    }

    public Employee searchEmployeeByDOB(LocalDate dob) {

        String sql = "SELECT e.empID, e.Fname, e.Lname, e.email, "
                + "e.HireDate, e.Salary, e.SSN "
                + "FROM employees e "
                + "JOIN demographics d ON e.empID = d.empID "
                + "WHERE d.DOB = ?";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setDate(1, java.sql.Date.valueOf(dob));

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return new Employee(
                            result.getInt("empID"),
                            result.getString("Fname"),
                            result.getString("Lname"),
                            result.getString("email"),
                            result.getDate("HireDate").toLocalDate(),
                            result.getBigDecimal("Salary"),
                            result.getString("SSN"));
                }
            }

        } catch (SQLException e) {
            System.out.println("Error searching employee by DOB: " + e.getMessage());
        }

        return null;
    }

    public Employee searchEmployeeBySSN(String ssn) {

        String sql = "SELECT empID, Fname, Lname, email, HireDate, Salary, SSN "
                + "FROM employees WHERE SSN = ?";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, ssn);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return new Employee(
                            result.getInt("empID"),
                            result.getString("Fname"),
                            result.getString("Lname"),
                            result.getString("email"),
                            result.getDate("HireDate").toLocalDate(),
                            result.getBigDecimal("Salary"),
                            result.getString("SSN"));
                }
            }

        } catch (SQLException e) {
            System.out.println("Error searching employee by SSN: " + e.getMessage());
        }

        return null;
    }

    public boolean updateEmployee(Employee employee) {

        String sql = "UPDATE employees SET Fname = ?, Lname = ?, email = ?, "
                + "HireDate = ?, Salary = ? WHERE empID = ?";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, employee.getFname());
            statement.setString(2, employee.getLname());
            statement.setString(3, employee.getEmail());
            statement.setDate(4, java.sql.Date.valueOf(employee.getHireDate()));
            statement.setBigDecimal(5, employee.getSalary());
            statement.setInt(6, employee.getEmpID());

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("Error updating employee: " + e.getMessage());
        }

        return false;
    }
}
