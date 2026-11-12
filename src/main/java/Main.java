
import dao.EmployeeDAO;
import model.Employee;
import database.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {

        EmployeeDAO employeeDAO = new EmployeeDAO();
        Scanner scanner = new Scanner(System.in);

        System.out.println("===== Employee Deletion =====");
        System.out.print("Enter employee ID: ");

        if (!scanner.hasNextInt()) {
            System.out.println("Invalid employee ID.");
            scanner.close();
            return;
        }

        int employeeID = scanner.nextInt();

        Employee employee = employeeDAO.getEmployeeByID(employeeID);

        if (employee == null) {
            System.out.println("No match for employee.");
            scanner.close();
            return;
        }

        System.out.println("\nEmployee Found:");
        System.out.println("Employee ID: " + employee.getEmpID());
        System.out.println("Name: " + employee.getFname() + " "
                           + employee.getLname());
        System.out.println("Email: " + employee.getEmail());

        System.out.print("\nAre you sure you want to delete this employee "
                         + "and all associated records? (Y/N): ");

        String confirmation = scanner.next();

        if (!confirmation.equalsIgnoreCase("Y")) {
            System.out.println("Deletion cancelled. No records were changed.");
            scanner.close();
            return;
        }

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            boolean deleted = employeeDAO.deleteEmployee(connection, employeeID);

            if (!deleted) {
                connection.rollback();
                System.out.println("No match for employee.");
                return;
            }

            System.out.println("\nEmployee deletion performed.");

            String[] tables = {
                "employees",
                "payroll",
                "employee_job_titles",
                "employee_division",
                "addresses",
                "demographics"
            };

            System.out.println("\n===== Deletion Verification =====");

            for (String table : tables) {

                String column = table.equals("employee_division")
                              ? "empid" : "empID";

                String sql = "SELECT COUNT(*) FROM " + table
                           + " WHERE " + column + " = ?";

                try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                    statement.setInt(1, employeeID);

                    try (ResultSet result = statement.executeQuery()) {

                        if (result.next()) {
                            System.out.println(table + ": "
                                + result.getInt(1) + " matching records");
                        }
                    }
                }
            }

            System.out.println("\nAll six tables have been checked.");

            System.out.println("\nChoose what to do:");
            System.out.println("C - Commit deletion permanently");
            System.out.println("R - Roll back and restore all records");

            String choice;

            while (true) {

                System.out.print("Enter C or R: ");
                choice = scanner.next();

                if (choice.equalsIgnoreCase("C")
                        || choice.equalsIgnoreCase("R")) {
                    break;
                }

                System.out.println("Invalid choice. Enter C or R.");
            }

            if (choice.equalsIgnoreCase("C")) {

                connection.commit();
                System.out.println("Employee and associated records "
                                   + "deleted permanently!");

            } else {

                connection.rollback();
                System.out.println("Deletion rolled back successfully!");
                System.out.println("Employee and associated records restored.");
            }

        } catch (SQLException e) {

            System.out.println("Database error: " + e.getMessage());

        } finally {
            scanner.close();
        }
    }
}
