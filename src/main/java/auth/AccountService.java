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

    public Optional<AccountSession> authenticate(String username, char[] password) throws SQLException {
        if (password.length > 128) {
            return Optional.empty();
        }

        String sql = """
                SELECT password_salt, password_hash, account_role, employee_id
                FROM app_accounts WHERE username = ? AND enabled = TRUE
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
                    return Optional.of(new AccountSession(normalized, role, employeeId));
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
        } finally {
            Arrays.fill(hash, (byte) 0);
        }
    }

    private static String normalizeUsername(String username) {
        return username.strip().toLowerCase(Locale.ROOT);
    }
}
