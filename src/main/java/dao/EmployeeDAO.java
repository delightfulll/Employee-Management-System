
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
}
