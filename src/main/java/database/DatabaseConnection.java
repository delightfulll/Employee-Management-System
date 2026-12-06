package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Central factory for JDBC connections.
 *
 * Every DAO and service obtains its connection here, so connection settings live
 * in exactly one place (low coupling). Credentials are read from environment
 * variables rather than being hard-coded, so no secrets are stored in source control.
 */
public class DatabaseConnection {

    // Connection settings are loaded once from the environment: DB_URL (JDBC URL), DB_USER and DB_PASSWORD
    private static final String URL = System.getenv("DB_URL");
    private static final String USER = System.getenv("DB_USER");
    private static final String PASSWORD = System.getenv("DB_PASSWORD");

    /**
     * Opens a new database connection. Callers are expected to close it,
     * normally with try-with-resources.
     *
     * @return a new open JDBC connection
     * @throws SQLException if the database cannot be reached or the credentials are rejected
     * @throws IllegalStateException if any required environment variable is not set
     */
    public static Connection getConnection() throws SQLException {

        // Fail fast with a clear message if the environment is not configured
        if (URL == null || USER == null || PASSWORD == null) {
            throw new IllegalStateException(
                    "Database connection environment variables are missing.");
        }

        // Create and return a fresh connection for the caller to manage
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}