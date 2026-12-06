package auth;

import database.DatabaseConnection;

import java.sql.SQLException;
import java.sql.Types;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

public final class AccountService {
    private static final byte[] DUMMY_SALT = Passwords.newSalt();
    private static final byte[] DUMMY_HASH = new byte[Passwords.HASH_BYTES];

    public record VerifiedEmployee(int employeeId, String firstName, String lastName, String email) {
    }

    public Optional<AccountSession> authenticate(String username, char[] password) throws SQLException {
        if (password.length > 128) {
            return Optional.empty();
        }

        String sql = """
                SELECT a.password_salt, a.password_hash, a.account_role, a.employee_id, e.Fname
                FROM app_accounts a
                LEFT JOIN employees e ON a.employee_id = e.empID
                WHERE a.username = ? AND a.enabled = TRUE
                """;
        String normalized = normalizeUsername(username);
        try (var connection = DatabaseConnection.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, normalized);
            try (var result = statement.executeQuery()) {
                if (result.next()) {
                    if (!Passwords.matches(password, result.getBytes("password_salt"),
                            result.getBytes("password_hash"))) {
                        return Optional.empty();
                    }
                    var role = AccountSession.Role.valueOf(result.getString("account_role"));
                    var employeeId = result.getObject("employee_id", Integer.class);
                    if (role == AccountSession.Role.EMPLOYEE && (employeeId == null || employeeId <= 0)) {
                        return Optional.empty();
                    }
                    String firstName = result.getString("Fname");
                    if (firstName != null) {
                        firstName = firstName.strip();
                    }
                    return Optional.of(new AccountSession(normalized, role, employeeId, firstName));
                }
            }
        }
        Passwords.matches(password, DUMMY_SALT, DUMMY_HASH);
        return Optional.empty();
    }

    public void createAccount(AccountSession administrator, String username, AccountSession.Role role,
                              Integer employeeId, char[] password) throws SQLException {
        if (administrator == null || administrator.role() != AccountSession.Role.HR_ADMIN) {
            throw new IllegalArgumentException("An HR administrator must sign in to create accounts.");
        }
        createAccount(username, role, employeeId, password);
    }

    public VerifiedEmployee verifyEmployeeForRegistration(
            String firstName, String lastName, String ssn, Integer employeeId) throws SQLException {
        String cleanFirst = firstName == null ? "" : firstName.strip();
        String cleanLast = lastName == null ? "" : lastName.strip();
        if (cleanFirst.isEmpty() || cleanLast.isEmpty()) {
            throw new IllegalArgumentException("First name and last name are required.");
        }

        String rawSsn = ssn == null ? "" : ssn.strip();
        if (!rawSsn.matches("[0-9]{3}-[0-9]{2}-[0-9]{4}")) {
            throw new IllegalArgumentException("Enter SSN in XXX-XX-XXXX format (e.g. 123-45-6789).");
        }
        String normalizedSsn = rawSsn.replace("-", "");

        if (employeeId != null && employeeId <= 0) {
            throw new IllegalArgumentException("Enter a valid positive employee ID.");
        }

        String sql = """
                SELECT e.empID, e.Fname, e.Lname, e.email,
                       EXISTS (SELECT 1 FROM app_accounts a WHERE a.employee_id = e.empID) AS has_account
                FROM employees e
                WHERE LOWER(TRIM(e.Fname)) = LOWER(?)
                  AND LOWER(TRIM(e.Lname)) = LOWER(?)
                  AND REPLACE(e.SSN, '-', '') = ?
                """ + (employeeId != null ? " AND e.empID = ?" : "");

        VerifiedEmployee matched = null;
        boolean hasAccount = false;
        int matchCount = 0;

        try (var connection = DatabaseConnection.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, cleanFirst);
            statement.setString(2, cleanLast);
            statement.setString(3, normalizedSsn);
            if (employeeId != null) {
                statement.setInt(4, employeeId);
            }

            try (var result = statement.executeQuery()) {
                while (result.next()) {
                    matchCount++;
                    if (matchCount == 1) {
                        matched = new VerifiedEmployee(
                                result.getInt("empID"),
                                result.getString("Fname"),
                                result.getString("Lname"),
                                result.getString("email"));
                        hasAccount = result.getBoolean("has_account");
                    }
                }
            }
        }

        if (matchCount == 0) {
            throw new IllegalArgumentException(
                    "No matching employee record found. Check your name, SSN, and employee ID.");
        }
        if (matchCount > 1) {
            throw new IllegalArgumentException(
                    "Multiple matching employee records found. Enter your employee ID as well.");
        }
        if (hasAccount) {
            throw new IllegalArgumentException(
                    "An account already exists for this employee. Please log in instead.");
        }
        return matched;
    }

    public void registerEmployeeAccount(
            String firstName, String lastName, String ssn, Integer employeeId,
            String username, char[] password) throws SQLException {
        VerifiedEmployee verified = verifyEmployeeForRegistration(firstName, lastName, ssn, employeeId);
        createAccount(username, AccountSession.Role.EMPLOYEE, verified.employeeId(), password);
    }

    public boolean testRegistrationEnabled() {
        return "true".equalsIgnoreCase(System.getenv("EMS_ENABLE_TEST_REGISTRATION"));
    }

    public void registerTestAccount(String username, AccountSession.Role role, Integer employeeId,
                                    char[] password) throws SQLException {
        if (!testRegistrationEnabled()) {
            throw new IllegalStateException("Test account registration is disabled.");
        }
        createAccount(username, role, employeeId, password);
    }

    void createAccount(String username, AccountSession.Role role, Integer employeeId, char[] password)
            throws SQLException {
        String normalized = normalizeUsername(username);
        if (!normalized.matches("[a-z0-9._-]{1,64}")) {
            throw new IllegalArgumentException("Use 1–64 letters, digits, periods, underscores, or hyphens for the username.");
        }
        if (password.length < 15 || password.length > 128) {
            throw new IllegalArgumentException("Use a password with 15–128 characters.");
        }
        if (role == AccountSession.Role.EMPLOYEE ? employeeId == null || employeeId <= 0 : employeeId != null) {
            throw new IllegalArgumentException("Employee accounts require a positive employee ID. HR accounts take no employee ID.");
        }

        String sql = """
                INSERT INTO app_accounts (username, password_salt, password_hash, account_role, employee_id)
                VALUES (?, ?, ?, ?, ?)
                """;
        byte[] salt = Passwords.newSalt();
        byte[] hash = Passwords.hash(password, salt);
        try (var connection = DatabaseConnection.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, normalized);
            statement.setBytes(2, salt);
            statement.setBytes(3, hash);
            statement.setString(4, role.name());
            statement.setObject(5, employeeId, Types.INTEGER);
            statement.executeUpdate();
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new IllegalArgumentException(
                        "That username is already taken or this employee already has an account.");
            }
            throw e;
        } finally {
            Arrays.fill(hash, (byte) 0);
        }
    }

    private static String normalizeUsername(String username) {
        return username.strip().toLowerCase(Locale.ROOT);
    }
}
