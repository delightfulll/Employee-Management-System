
package dao;

import database.DatabaseConnection;
import model.Employee;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

public class EmployeeDAO {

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
                        result.getString("SSN")
                    );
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
                        result.getString("SSN")
                    );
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
                        result.getString("SSN")
                    );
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
                        result.getString("SSN")
                    );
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

    public boolean deleteEmployee(Connection connection, int empID)
            throws SQLException {

        String checkSQL = "SELECT empID FROM employees "
                        + "WHERE empID = ? FOR UPDATE";

        try (PreparedStatement checkStatement =
                 connection.prepareStatement(checkSQL)) {

            checkStatement.setInt(1, empID);

            try (ResultSet result = checkStatement.executeQuery()) {

                if (!result.next()) {
                    return false;
                }
            }
        }

        String[] deleteSQL = {
            "DELETE FROM payroll WHERE empID = ?",
            "DELETE FROM employee_job_titles WHERE empID = ?",
            "DELETE FROM employee_division WHERE empid = ?",
            "DELETE FROM addresses WHERE empID = ?",
            "DELETE FROM demographics WHERE empID = ?",
            "DELETE FROM employees WHERE empID = ?"
        };

        for (String sql : deleteSQL) {

            try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

                statement.setInt(1, empID);
                statement.executeUpdate();
            }
        }

        return true;
    }
}
