
import database.DatabaseConnection;
import java.sql.Connection;

public class DatabaseTest {
    public static void main(String[] args) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            System.out.println("Database connection successful!");
            System.out.println("Connected database: " + connection.getCatalog());
            System.out.println("Employee Management System is ready.");
        } catch (Exception e) {
            System.out.println("Database connection failed: " + e.getMessage());
            System.exit(1);
        }
    }
}
