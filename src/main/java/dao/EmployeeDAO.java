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

/**
 * Data Access Object (DAO) for employee data.
 *
 * All SQL that reads or writes employees, demographics, addresses, job titles and
 * divisions lives here, so the UI never talks to the database directly. This keeps
 * persistence separate from presentation (low coupling, high cohesion). Every
 * query uses PreparedStatement parameters to prevent SQL injection, and methods that
 * change several tables run inside a transaction so the data is never left half-saved.
 */
public class EmployeeDAO {

    /**
     * Loads all job titles for drop-down lists.
     *
     * @return map of job title ID to title text, sorted alphabetically (insertion order preserved)
     * @throws SQLException if the query fails
     */
    public Map<Integer, String> getJobTitles() throws SQLException {
        String sql = "SELECT job_titleID, job_title FROM job_titles ORDER BY job_title, job_titleID";
        // LinkedHashMap keeps the sorted order returned by the database
        Map<Integer, String> titles = new LinkedHashMap<>();

        // try-with-resources closes the connection, statement and result set automatically
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet result = statement.executeQuery()) {

            // Copy each row into the map
            while (result.next()) {
                titles.put(result.getInt("job_titleID"), result.getString("job_title"));
            }
        }

        return titles;
    }

    /**
     * Loads all divisions (departments) for drop-down lists.
     *
     * @return map of division ID to division name, sorted by name
     * @throws SQLException if the query fails
     */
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

    /**
     * Finds the division an employee currently belongs to.
     *
     * @param empID the employee's ID
     * @return the division ID, or null if the employee has no division
     * @throws SQLException if the query fails
     */
    public Integer getEmployeeDivisionId(int empID) throws SQLException {
        String sql = "SELECT divID FROM employee_division WHERE empID = ? LIMIT 1";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, empID);
            try (ResultSet result = statement.executeQuery()) {
                // Return null when there is no row so callers can show "no division"
                return result.next() ? result.getInt("divID") : null;
            }
        }
    }

    /** Existing employees that share this email or SSN. */
    // Matches on either field because both e-mail and SSN are supposed to be unique per person
    public List<String> findPossibleDuplicates(String email, String ssn) throws SQLException {
        String sql = "SELECT empID, Fname, Lname FROM employees WHERE email = ? OR SSN = ? ORDER BY empID";
        // Each match is formatted as readable text such as "Jane Doe (ID 5)" for a warning dialog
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
    // Two sub-queries build comma-separated lists of titles and divisions in a single round trip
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
            // The same employee ID is used for both sub-queries
            statement.setInt(2, empID);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return "";
                }
                // Replace missing values with friendly placeholders; \u00b7 is a middle dot separator
                String titles = result.getString("titles");
                String divisions = result.getString("divisions");
                return (titles == null ? "No job title" : titles) + "  \u00b7  "
                        + (divisions == null ? "No division" : divisions);
            }
        }
    }

    /**
     * Adds a new employee with a job title but no division (convenience overload).
     *
     * @param employee the employee to insert (its ID is ignored; a new one is generated)
     * @param dob date of birth
     * @param jobTitleID the job title to assign
     * @return the generated employee ID
     * @throws SQLException if the insert fails
     */
    public int addEmployee(Employee employee, LocalDate dob, int jobTitleID) throws SQLException {
        return addEmployee(employee, dob, jobTitleID, null);
    }

    /**
     * Adds a new employee together with their date of birth, job title and optional division.
     * All inserts happen in one transaction: either every row is saved or none is.
     *
     * @param employee the employee data to insert
     * @param dob date of birth (stored in the demographics table)
     * @param jobTitleID job title to assign
     * @param divisionID division to assign, or null for none
     * @return the newly generated employee ID
     * @throws SQLException if the insert fails or no ID could be generated
     */
    public int addEmployee(Employee employee, LocalDate dob, int jobTitleID, Integer divisionID)
            throws SQLException {
        // One INSERT statement per table that receives data
        String employeeSql = "INSERT INTO employees (empID, Fname, Lname, email, HireDate, Salary, SSN) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        String demographicsSql = "INSERT INTO demographics (empID, DOB) VALUES (?, ?)";
        String jobTitleSql = "INSERT INTO employee_job_titles (empID, job_titleID) VALUES (?, ?)";
        String divisionSql = "INSERT INTO employee_division (empID, divID) VALUES (?, ?)";

        try (Connection connection = DatabaseConnection.getConnection()) {
            // Turn off auto-commit so all inserts form a single transaction
            connection.setAutoCommit(false);

            // Statements are prepared once and reused for each retry
            try (PreparedStatement employeeStatement = connection.prepareStatement(employeeSql);
                 PreparedStatement demographicsStatement = connection.prepareStatement(demographicsSql);
                 PreparedStatement jobTitleStatement = connection.prepareStatement(jobTitleSql);
                 PreparedStatement divisionStatement = connection.prepareStatement(divisionSql)) {

                // Parameter 1 (the ID) is set inside the retry loop; the other values never change
                employeeStatement.setString(2, employee.getFname());
                employeeStatement.setString(3, employee.getLname());
                employeeStatement.setString(4, employee.getEmail());
                employeeStatement.setDate(5, java.sql.Date.valueOf(employee.getHireDate()));
                employeeStatement.setBigDecimal(6, employee.getSalary());
                employeeStatement.setString(7, employee.getSSN());
                demographicsStatement.setDate(2, java.sql.Date.valueOf(dob));
                jobTitleStatement.setInt(2, jobTitleID);

                // Retry up to 20 times in case another user takes the same ID at the same moment
                for (int attempt = 0; attempt < 20; attempt++) {
                    // Pick the next free ID (current maximum + 1)
                    int employeeID = nextEmployeeId(connection);
                    employeeStatement.setInt(1, employeeID);

                    try {
                        employeeStatement.executeUpdate();
                    } catch (SQLException failure) {
                        // MySQL error 1062 = duplicate key. Roll back and, if the ID really was taken, loop to try the next one
                        if (failure.getErrorCode() == 1062) {
                            connection.rollback();

                            if (employeeIdExists(connection, employeeID)) {
                                continue;
                            }
                        }

                        // Any other failure (or a duplicate on a different column such as e-mail) is a real error
                        throw failure;
                    }

                    // Employee row saved: now save the related rows using the same ID
                    demographicsStatement.setInt(1, employeeID);
                    demographicsStatement.executeUpdate();

                    jobTitleStatement.setInt(1, employeeID);
                    jobTitleStatement.executeUpdate();

                    // Division is optional
                    if (divisionID != null) {
                        divisionStatement.setInt(1, employeeID);
                        divisionStatement.setInt(2, divisionID);
                        divisionStatement.executeUpdate();
                    }

                    // Everything succeeded, so make the changes permanent
                    connection.commit();
                    return employeeID;
                }

                // All attempts failed
                throw new SQLException("Could not generate an available employee ID.");

            } catch (SQLException failure) {
                // Undo any partial work before reporting the error to the caller
                rollback(connection, failure);
                throw failure;
            }
        }
    }

    /**
     * Computes the next employee ID as the current largest ID plus one
     * (COALESCE returns 0 when the table is empty so the first ID is 1).
     *
     * @param connection the connection taking part in the current transaction
     * @return the candidate ID
     * @throws SQLException if the query fails
     */
    private int nextEmployeeId(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COALESCE(MAX(empID), 0) + 1 FROM employees");
                ResultSet result = statement.executeQuery()) {

            result.next();
            return result.getInt(1);
        }
    }

    /**
     * Checks whether an employee ID is already in use.
     *
     * @param connection the connection taking part in the current transaction
     * @param employeeID the ID to test
     * @return true if a row with that ID exists
     * @throws SQLException if the query fails
     */
    private boolean employeeIdExists(Connection connection, int employeeID) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT empID FROM employees WHERE empID = ?")) {

            statement.setInt(1, employeeID);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    /**
     * Loads one employee by ID (core fields only). Errors are printed and null is returned.
     *
     * @param empID the employee's ID
     * @return the employee, or null if not found or the query failed
     */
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

    /**
     * Converts the current row of a ResultSet into an Employee object.
     * Shared by every query that selects the standard employee columns.
     *
     * @param result a result set positioned on a valid row
     * @return the populated Employee
     * @throws SQLException if a column cannot be read
     */
    private Employee readEmployee(ResultSet result) throws SQLException {
        return new Employee(
                result.getInt("empID"),
                result.getString("Fname"),
                result.getString("Lname"),
                result.getString("email"),
                // HireDate can be NULL in the database, so check before converting to LocalDate
                result.getDate("HireDate") == null
                        ? null
                        : result.getDate("HireDate").toLocalDate(),
                result.getBigDecimal("Salary"),
                result.getString("SSN"));
    }

    /**
     * Finds the first employee with an exact first and last name match.
     *
     * @param firstName first name
     * @param lastName last name
     * @return the employee, or null if none found or the query failed
     */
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

    /**
     * Finds the first employee with a given date of birth (joins the demographics table).
     *
     * @param dob the date of birth to look for
     * @return the employee, or null if none found or the query failed
     */
    public Employee searchEmployeeByDOB(LocalDate dob) {
        // DOB is stored in demographics, so a join is required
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

    /**
     * Finds the first employee with a given social security number.
     *
     * @param ssn the SSN to look for
     * @return the employee, or null if none found or the query failed
     */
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

    /**
     * One search hit: the employee plus a text summary of their job title(s).
     *
     * @param employee the matching employee
     * @param jobTitle comma-separated job titles, or "Unassigned"
     */
    public record EmployeeSearchResult(Employee employee, String jobTitle) {
    }

    /**
     * Searches by employee ID.
     *
     * @param empID the employee ID
     * @return all matches (at most one)
     * @throws SQLException if the query fails
     */
    public List<EmployeeSearchResult> searchEmployeesById(int empID) throws SQLException {
        return runEmployeeSearch("e.empID = ?", empID);
    }

    /**
     * Searches by exact first and last name.
     *
     * @param firstName first name
     * @param lastName last name
     * @return all matching employees
     * @throws SQLException if the query fails
     */
    public List<EmployeeSearchResult> searchEmployeesByName(String firstName, String lastName)
            throws SQLException {
        return runEmployeeSearch("e.Fname = ? AND e.Lname = ?", firstName, lastName);
    }

    /**
     * Searches by date of birth.
     *
     * @param dob the date of birth
     * @return all matching employees
     * @throws SQLException if the query fails
     */
    public List<EmployeeSearchResult> searchEmployeesByDOB(LocalDate dob) throws SQLException {
        return runEmployeeSearch("d.DOB = ?", java.sql.Date.valueOf(dob));
    }

    /**
     * Searches by SSN.
     *
     * @param ssn the social security number
     * @return all matching employees
     * @throws SQLException if the query fails
     */
    public List<EmployeeSearchResult> searchEmployeesBySSN(String ssn) throws SQLException {
        return runEmployeeSearch("e.SSN = ?", ssn);
    }

    // Shared search engine: each public search method above only supplies its WHERE condition and parameters
    private List<EmployeeSearchResult> runEmployeeSearch(String whereClause, Object... params)
            throws SQLException {

        // The WHERE clause is inserted with formatted(); it only ever comes from the fixed strings above, never from user input, and user values are always bound as parameters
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

        // Collect results in order
        List<EmployeeSearchResult> results = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            // Bind each parameter by position (JDBC positions start at 1)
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

    /**
     * Loads the raw demographics row for display on a details screen.
     *
     * @param empID the employee's ID
     * @return map of column name to value ("N/A" for NULL), excluding the ID column
     * @throws SQLException if the query fails
     */
    public Map<String, String> getDemographicData(int empID) throws SQLException {
        String sql = "SELECT * FROM demographics WHERE empID = ?";
        Map<String, String> data = new LinkedHashMap<>();

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, empID);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    // Metadata lets the code read every column without hard-coding column names
                    var meta = result.getMetaData();

                    for (int i = 1; i <= meta.getColumnCount(); i++) {
                        String column = meta.getColumnLabel(i);

                        // The employee ID is already known by the caller, so skip it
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

    /**
     * Loads an employee with all profile fields (DOB, phone, emergency contact, address) for editing.
     *
     * @param empID the employee's ID
     * @return the fully populated employee, or null if not found
     * @throws SQLException if the query fails
     */
    public Employee getEmployeeForEdit(int empID) throws SQLException {
        // LEFT JOINs make sure the employee is returned even if profile or address rows do not exist yet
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

                // Start with the core fields, then add the optional profile details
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

    /**
     * Saves changes to an employee without changing their division (convenience overload).
     *
     * @param employee the employee with updated values
     * @return true if the employee existed and was updated
     * @throws SQLException if the update fails
     */
    public boolean updateEmployee(Employee employee) throws SQLException {
        return updateEmployee(employee, null);
    }

    /**
     * Updates an employee's core data, demographics, address and optionally division in one transaction.
     *
     * @param employee the employee with updated values
     * @param divisionID new division, or null to leave the division unchanged
     * @return true if updated, false if no employee with that ID exists
     * @throws SQLException if the update fails
     */
    public boolean updateEmployee(Employee employee, Integer divisionID) throws SQLException {
        String employeeSql = """
                UPDATE employees
                SET Fname = ?, Lname = ?, email = ?, HireDate = ?, Salary = ?, SSN = ?
                WHERE empID = ?
                """;

        // "Upsert": insert the demographics row, or update it if one already exists for this employee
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

        // Transaction: employee, demographics, address and division must all succeed together
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                try (PreparedStatement statement = connection.prepareStatement(employeeSql)) {
                    statement.setString(1, employee.getFname());
                    statement.setString(2, employee.getLname());
                    statement.setString(3, employee.getEmail());

                    // Hire date may be missing, so write an explicit NULL when it is
                    if (employee.getHireDate() == null) {
                        statement.setNull(4, java.sql.Types.DATE);
                    } else {
                        statement.setDate(4, java.sql.Date.valueOf(employee.getHireDate()));
                    }

                    statement.setBigDecimal(5, employee.getSalary());
                    statement.setString(6, employee.getSSN());
                    statement.setInt(7, employee.getEmpID());

                    if (statement.executeUpdate() == 0) {
                        // No row changed means the employee does not exist
                        connection.rollback();
                        return false;
                    }
                }

                // Save demographic details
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

                // Address handling is shared with updatePersonalDetails
                saveAddress(connection, employee);

                // Changing division = delete the old assignment and insert the new one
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
                // Roll back on any failure so no partial changes are saved
                rollback(connection, failure);
                throw failure;
            }
        }
    }

    /**
     * Updates only the personal details (DOB, phone, emergency contact, address).
     * Used when an employee completes their own profile, so salary and job data cannot be touched.
     *
     * @param employee the employee holding the new personal details
     * @throws SQLException if the update fails
     */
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

    /**
     * Saves, updates or removes an employee's address.
     * If every address field is blank the address is deleted; if only some are filled in
     * the data is rejected so a half-complete address is never stored.
     *
     * @param connection the connection taking part in the current transaction
     * @param employee the employee holding the address fields
     * @throws SQLException if a statement fails
     * @throws IllegalArgumentException if the address is only partly filled in
     */
    private void saveAddress(Connection connection, Employee employee) throws SQLException {
        // Normalize all fields: blank text becomes null
        String street = clean(employee.getStreetAddress());
        String city = clean(employee.getCity());
        String state = clean(employee.getState());
        String zip = clean(employee.getZip());

        boolean allBlank = street == null && city == null && state == null && zip == null;

        // Nothing entered: remove any stored address
        if (allBlank) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM addresses WHERE empID = ?")) {
                statement.setInt(1, employee.getEmpID());
                statement.executeUpdate();
            }

            return;
        }

        // Partial address: reject it
        if (street == null || city == null || state == null || zip == null) {
            throw new IllegalArgumentException(
                    "Enter the street, city, state, and ZIP code, or leave all address fields blank.");
        }

        // City and state are stored in lookup tables, so resolve their IDs first
        int cityID = findOrCreateCity(connection, city);
        int stateID = findState(connection, state);

        // Upsert the address row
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

    /**
     * Finds a city by name (case-insensitive) or inserts it if it does not exist.
     *
     * @param connection the connection taking part in the current transaction
     * @param city the city name
     * @return the city's ID
     * @throws SQLException if the lookup or insert fails
     */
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

        // Not found: create the city and read back the auto-generated ID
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

    /**
     * Looks up a state's ID from its two-letter abbreviation.
     *
     * @param connection the connection taking part in the current transaction
     * @param abbreviation e.g. "AL" (case-insensitive)
     * @return the state's ID
     * @throws SQLException if the query fails
     * @throws IllegalArgumentException if the abbreviation is unknown
     */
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

    /**
     * Trims a string and converts blank or null values to null.
     *
     * @param value the raw text
     * @return the trimmed text, or null if blank
     */
    private static String clean(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.strip();
    }

    /**
     * Permanently deletes an employee and all dependent rows in one transaction.
     * Child tables are cleared first so foreign-key constraints are not violated.
     *
     * @param empID the employee's ID
     * @return true if the employee was deleted, false if no such employee existed
     * @throws SQLException if a delete fails
     */
    public boolean deleteEmployee(int empID) throws SQLException {
        // Tables that reference the employee; they must be emptied before the employees row can be removed. The names come from this fixed list, never from user input.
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
                // Delete dependent rows for each table
                for (String table : tables) {
                    String sql = "DELETE FROM " + table + " WHERE empID = ?";

                    try (PreparedStatement statement = connection.prepareStatement(sql)) {
                        statement.setInt(1, empID);
                        statement.executeUpdate();
                    }
                }

                // Finally delete the employee row itself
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

    /**
     * Rolls back the transaction. If the rollback itself fails, that error is attached to
     * the original failure (as a suppressed exception) so neither is lost.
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