
package dao;

import database.DatabaseConnection;
import model.Employee;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
                    int employeeID = nextEmployeeId(connection);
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

    private int nextEmployeeId(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection
                .prepareStatement("SELECT COALESCE(MAX(empID), 0) + 1 FROM employees");
                ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getInt(1);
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

    public record EmployeeSearchResult(Employee employee, String jobTitle) {
    }

    public List<EmployeeSearchResult> searchEmployeesById(int empID) throws SQLException {
        return runEmployeeSearch("e.empID = ?", empID);
    }

    public List<EmployeeSearchResult> searchEmployeesByName(String firstName, String lastName) throws SQLException {
        return runEmployeeSearch("e.Fname = ? AND e.Lname = ?", firstName, lastName);
    }

    public List<EmployeeSearchResult> searchEmployeesByDOB(LocalDate dob) throws SQLException {
        return runEmployeeSearch("d.DOB = ?", java.sql.Date.valueOf(dob));
    }

    public List<EmployeeSearchResult> searchEmployeesBySSN(String ssn) throws SQLException {
        return runEmployeeSearch("e.SSN = ?", ssn);
    }

    private List<EmployeeSearchResult> runEmployeeSearch(String whereClause, Object... params) throws SQLException {
        String sql = """
                SELECT e.empID, e.Fname, e.Lname, e.email, e.HireDate, e.Salary, e.SSN,
                       COALESCE(GROUP_CONCAT(DISTINCT j.job_title ORDER BY j.job_title SEPARATOR ', '), 'Unassigned') AS job_title
                FROM employees e
                LEFT JOIN demographics d ON e.empID = d.empID
                LEFT JOIN employee_job_titles ejt ON e.empID = ejt.empID
                LEFT JOIN job_titles j ON ejt.job_titleID = j.job_titleID
                WHERE %s
                GROUP BY e.empID, e.Fname, e.Lname, e.email, e.HireDate, e.Salary, e.SSN
                ORDER BY e.Lname, e.Fname, e.empID
                """.formatted(whereClause);

        List<EmployeeSearchResult> results = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                statement.setObject(i + 1, params[i]);
            }
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    Employee employee = new Employee(
                            result.getInt("empID"),
                            result.getString("Fname"),
                            result.getString("Lname"),
                            result.getString("email"),
                            result.getDate("HireDate").toLocalDate(),
                            result.getBigDecimal("Salary"),
                            result.getString("SSN"));
                    results.add(new EmployeeSearchResult(employee, result.getString("job_title")));
                }
            }
        }
        return results;
    }

    public Map<String, String> getDemographicData(int empID) throws SQLException {
        String sql = "SELECT * FROM demographics WHERE empID = ?";
        Map<String, String> data = new LinkedHashMap<>();

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, empID);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    var meta = result.getMetaData();
                    for (int i = 1; i <= meta.getColumnCount(); i++) {
                        String column = meta.getColumnLabel(i);
                        if ("empID".equalsIgnoreCase(column)) {
                            continue;
                        }
                        Object value = result.getObject(i);
                        data.put(column, value == null ? "N/A" : value.toString());
                    }
                }
            }
        }
        return data;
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
