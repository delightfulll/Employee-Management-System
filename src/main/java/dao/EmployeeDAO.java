package dao;

import database.DatabaseConnection;
import model.Employee;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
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

    public Map<Integer, String> getDivisions() throws SQLException {
        String sql = "SELECT divID, Name FROM division ORDER BY Name, divID";
        Map<Integer, String> divisions = new LinkedHashMap<>();

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                divisions.put(result.getInt("divID"), result.getString("Name"));
            }
        }

        return divisions;
    }

    public Integer getEmployeeDivisionId(int empID) throws SQLException {
        String sql = "SELECT divID FROM employee_division WHERE empID = ? LIMIT 1";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, empID);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getInt("divID") : null;
            }
        }
    }

    /** Existing employees that share this email or SSN. */
    public List<String> findPossibleDuplicates(String email, String ssn) throws SQLException {
        String sql = "SELECT empID, Fname, Lname FROM employees WHERE email = ? OR SSN = ? ORDER BY empID";
        List<String> matches = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            statement.setString(2, ssn);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    matches.add(result.getString("Fname") + " " + result.getString("Lname")
                            + " (ID " + result.getInt("empID") + ")");
                }
            }
        }

        return matches;
    }

    /** Job titles and divisions for one employee, for display. */
    public String getAssignmentSummary(int empID) throws SQLException {
        String sql = """
                SELECT
                  (SELECT GROUP_CONCAT(DISTINCT j.job_title ORDER BY j.job_title SEPARATOR ', ')
                     FROM employee_job_titles a JOIN job_titles j ON a.job_titleID = j.job_titleID
                    WHERE a.empID = ?) AS titles,
                  (SELECT GROUP_CONCAT(DISTINCT d.Name ORDER BY d.Name SEPARATOR ', ')
                     FROM employee_division e JOIN division d ON e.divID = d.divID
                    WHERE e.empID = ?) AS divisions
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, empID);
            statement.setInt(2, empID);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return "";
                }
                String titles = result.getString("titles");
                String divisions = result.getString("divisions");
                return (titles == null ? "No job title" : titles) + "  \u00b7  "
                        + (divisions == null ? "No division" : divisions);
            }
        }
    }

    public int addEmployee(Employee employee, LocalDate dob, int jobTitleID) throws SQLException {
        return addEmployee(employee, dob, jobTitleID, null);
    }

    public int addEmployee(Employee employee, LocalDate dob, int jobTitleID, Integer divisionID)
            throws SQLException {
        String employeeSql = "INSERT INTO employees (empID, Fname, Lname, email, HireDate, Salary, SSN) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        String demographicsSql = "INSERT INTO demographics (empID, DOB) VALUES (?, ?)";
        String jobTitleSql = "INSERT INTO employee_job_titles (empID, job_titleID) VALUES (?, ?)";
        String divisionSql = "INSERT INTO employee_division (empID, divID) VALUES (?, ?)";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try (PreparedStatement employeeStatement = connection.prepareStatement(employeeSql);
                 PreparedStatement demographicsStatement = connection.prepareStatement(demographicsSql);
                 PreparedStatement jobTitleStatement = connection.prepareStatement(jobTitleSql);
                 PreparedStatement divisionStatement = connection.prepareStatement(divisionSql)) {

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

                    if (divisionID != null) {
                        divisionStatement.setInt(1, employeeID);
                        divisionStatement.setInt(2, divisionID);
                        divisionStatement.executeUpdate();
                    }

                    connection.commit();
                    return employeeID;
                }

                throw new SQLException("Could not generate an available employee ID.");

            } catch (SQLException failure) {
                rollback(connection, failure);
                throw failure;
            }
        }
    }

    private int nextEmployeeId(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COALESCE(MAX(empID), 0) + 1 FROM employees");
                ResultSet result = statement.executeQuery()) {

            result.next();
            return result.getInt(1);
        }
    }

    private boolean employeeIdExists(Connection connection, int employeeID) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT empID FROM employees WHERE empID = ?")) {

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
                    return readEmployee(result);
                }
            }

        } catch (SQLException e) {
            System.out.println("Error retrieving employee: " + e.getMessage());
        }

        return null;
    }

    private Employee readEmployee(ResultSet result) throws SQLException {
        return new Employee(
                result.getInt("empID"),
                result.getString("Fname"),
                result.getString("Lname"),
                result.getString("email"),
                result.getDate("HireDate") == null
                        ? null
                        : result.getDate("HireDate").toLocalDate(),
                result.getBigDecimal("Salary"),
                result.getString("SSN"));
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
                    return readEmployee(result);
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
                    return readEmployee(result);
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
                    return readEmployee(result);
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

    public List<EmployeeSearchResult> searchEmployeesByName(String firstName, String lastName)
            throws SQLException {
        return runEmployeeSearch("e.Fname = ? AND e.Lname = ?", firstName, lastName);
    }

    public List<EmployeeSearchResult> searchEmployeesByDOB(LocalDate dob) throws SQLException {
        return runEmployeeSearch("d.DOB = ?", java.sql.Date.valueOf(dob));
    }

    public List<EmployeeSearchResult> searchEmployeesBySSN(String ssn) throws SQLException {
        return runEmployeeSearch("e.SSN = ?", ssn);
    }

    private List<EmployeeSearchResult> runEmployeeSearch(String whereClause, Object... params)
            throws SQLException {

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
                """
                .formatted(whereClause);

        List<EmployeeSearchResult> results = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            for (int i = 0; i < params.length; i++) {
                statement.setObject(i + 1, params[i]);
            }

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    results.add(new EmployeeSearchResult(
                            readEmployee(result),
                            result.getString("job_title")));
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

    public Employee getEmployeeForEdit(int empID) throws SQLException {
        String sql = """
                SELECT e.empID, e.Fname, e.Lname, e.email, e.HireDate, e.Salary, e.SSN,
                       d.DOB, d.phone, d.emergencyContactName, d.emergencyContactMobile,
                       a.street, c.cityName, s.abbreviation, a.zip
                FROM employees e
                LEFT JOIN demographics d ON e.empID = d.empID
                LEFT JOIN addresses a ON e.empID = a.empID
                LEFT JOIN cities c ON a.cityID = c.cityID
                LEFT JOIN states s ON a.stateID = s.stateID
                WHERE e.empID = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, empID);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return null;
                }

                Employee employee = readEmployee(result);

                java.sql.Date dob = result.getDate("DOB");
                employee.setDOB(dob == null ? null : dob.toLocalDate());

                employee.setPhone(result.getString("phone"));
                employee.setEmergencyContactName(result.getString("emergencyContactName"));
                employee.setEmergencyContactMobile(result.getString("emergencyContactMobile"));

                employee.setStreetAddress(result.getString("street"));
                employee.setCity(result.getString("cityName"));
                employee.setState(result.getString("abbreviation"));
                employee.setZip(result.getString("zip"));

                return employee;
            }
        }
    }

    public boolean updateEmployee(Employee employee) throws SQLException {
        return updateEmployee(employee, null);
    }

    public boolean updateEmployee(Employee employee, Integer divisionID) throws SQLException {
        String employeeSql = """
                UPDATE employees
                SET Fname = ?, Lname = ?, email = ?, HireDate = ?, Salary = ?, SSN = ?
                WHERE empID = ?
                """;

        String demographicsSql = """
                INSERT INTO demographics
                    (empID, DOB, phone, emergencyContactName, emergencyContactMobile)
                VALUES (?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    DOB = VALUES(DOB),
                    phone = VALUES(phone),
                    emergencyContactName = VALUES(emergencyContactName),
                    emergencyContactMobile = VALUES(emergencyContactMobile)
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                try (PreparedStatement statement = connection.prepareStatement(employeeSql)) {
                    statement.setString(1, employee.getFname());
                    statement.setString(2, employee.getLname());
                    statement.setString(3, employee.getEmail());

                    if (employee.getHireDate() == null) {
                        statement.setNull(4, java.sql.Types.DATE);
                    } else {
                        statement.setDate(4, java.sql.Date.valueOf(employee.getHireDate()));
                    }

                    statement.setBigDecimal(5, employee.getSalary());
                    statement.setString(6, employee.getSSN());
                    statement.setInt(7, employee.getEmpID());

                    if (statement.executeUpdate() == 0) {
                        connection.rollback();
                        return false;
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(demographicsSql)) {
                    statement.setInt(1, employee.getEmpID());

                    if (employee.getDOB() == null) {
                        statement.setNull(2, java.sql.Types.DATE);
                    } else {
                        statement.setDate(2, java.sql.Date.valueOf(employee.getDOB()));
                    }

                    statement.setString(3, employee.getPhone());
                    statement.setString(4, employee.getEmergencyContactName());
                    statement.setString(5, employee.getEmergencyContactMobile());
                    statement.executeUpdate();
                }

                saveAddress(connection, employee);

                if (divisionID != null) {
                    try (PreparedStatement deleteDiv = connection.prepareStatement(
                            "DELETE FROM employee_division WHERE empID = ?")) {
                        deleteDiv.setInt(1, employee.getEmpID());
                        deleteDiv.executeUpdate();
                    }
                    try (PreparedStatement insertDiv = connection.prepareStatement(
                            "INSERT INTO employee_division (empID, divID) VALUES (?, ?)")) {
                        insertDiv.setInt(1, employee.getEmpID());
                        insertDiv.setInt(2, divisionID);
                        insertDiv.executeUpdate();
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

    public void updatePersonalDetails(Employee employee) throws SQLException {
        String demographicsSql = """
                INSERT INTO demographics
                    (empID, DOB, phone, emergencyContactName, emergencyContactMobile)
                VALUES (?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    DOB = VALUES(DOB),
                    phone = VALUES(phone),
                    emergencyContactName = VALUES(emergencyContactName),
                    emergencyContactMobile = VALUES(emergencyContactMobile)
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                try (PreparedStatement statement = connection.prepareStatement(demographicsSql)) {
                    statement.setInt(1, employee.getEmpID());

                    if (employee.getDOB() == null) {
                        statement.setNull(2, java.sql.Types.DATE);
                    } else {
                        statement.setDate(2, java.sql.Date.valueOf(employee.getDOB()));
                    }

                    statement.setString(3, employee.getPhone());
                    statement.setString(4, employee.getEmergencyContactName());
                    statement.setString(5, employee.getEmergencyContactMobile());
                    statement.executeUpdate();
                }

                saveAddress(connection, employee);

                connection.commit();
            } catch (SQLException | RuntimeException failure) {
                rollback(connection, failure);
                throw failure;
            }
        }
    }

    private void saveAddress(Connection connection, Employee employee) throws SQLException {
        String street = clean(employee.getStreetAddress());
        String city = clean(employee.getCity());
        String state = clean(employee.getState());
        String zip = clean(employee.getZip());

        boolean allBlank = street == null && city == null && state == null && zip == null;

        if (allBlank) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM addresses WHERE empID = ?")) {
                statement.setInt(1, employee.getEmpID());
                statement.executeUpdate();
            }

            return;
        }

        if (street == null || city == null || state == null || zip == null) {
            throw new IllegalArgumentException(
                    "Enter the street, city, state, and ZIP code, or leave all address fields blank.");
        }

        int cityID = findOrCreateCity(connection, city);
        int stateID = findState(connection, state);

        String sql = """
                INSERT INTO addresses (empID, street, cityID, stateID, zip)
                VALUES (?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    street = VALUES(street),
                    cityID = VALUES(cityID),
                    stateID = VALUES(stateID),
                    zip = VALUES(zip)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, employee.getEmpID());
            statement.setString(2, street);
            statement.setInt(3, cityID);
            statement.setInt(4, stateID);
            statement.setString(5, zip);
            statement.executeUpdate();
        }
    }

    private int findOrCreateCity(Connection connection, String city) throws SQLException {
        String lookupSql = "SELECT cityID FROM cities WHERE LOWER(cityName) = LOWER(?) LIMIT 1";

        try (PreparedStatement statement = connection.prepareStatement(lookupSql)) {
            statement.setString(1, city);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getInt("cityID");
                }
            }
        }

        String insertSql = "INSERT INTO cities (cityName) VALUES (?)";

        try (PreparedStatement statement = connection.prepareStatement(
                insertSql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, city);
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        throw new SQLException("Could not create the city record.");
    }

    private int findState(Connection connection, String abbreviation) throws SQLException {
        String sql = "SELECT stateID FROM states WHERE abbreviation = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, abbreviation.toUpperCase());

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getInt("stateID");
                }
            }
        }

        throw new IllegalArgumentException(
                "The state abbreviation does not exist in the states table.");
    }

    private static String clean(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.strip();
    }

    public boolean deleteEmployee(int empID) throws SQLException {
        String[] tables = {
                "payroll",
                "employee_job_titles",
                "employee_division",
                "addresses",
                "demographics"
        };

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                for (String table : tables) {
                    String sql = "DELETE FROM " + table + " WHERE empID = ?";

                    try (PreparedStatement statement = connection.prepareStatement(sql)) {
                        statement.setInt(1, empID);
                        statement.executeUpdate();
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM employees WHERE empID = ?")) {

                    statement.setInt(1, empID);

                    if (statement.executeUpdate() == 0) {
                        connection.rollback();
                        return false;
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

    private static void rollback(Connection connection, Throwable failure) {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            failure.addSuppressed(rollbackFailure);
        }
    }
}