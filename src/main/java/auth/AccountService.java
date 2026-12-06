package auth;

import database.DatabaseConnection;

import java.sql.SQLException;
import java.sql.Types;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * Business-logic service for user accounts: sign-in, account creation and
 * employee self-registration.
 *
 * This class sits between the UI screens and the database. Screens never write SQL
 * for accounts; they call these methods, which validate input, hash passwords
 * (via Passwords) and run parameterized SQL statements (which prevent SQL injection).
 */
public final class AccountService {
    // A throw-away salt/hash pair used to burn the same time as a real check when the username does not exist (prevents username enumeration through response timing)
    private static final byte[] DUMMY_SALT = Passwords.newSalt();
    private static final byte[] DUMMY_HASH = new byte[Passwords.HASH_BYTES];

    /**
     * Minimal employee details returned after identity verification during registration.
     *
     * @param employeeId the matched employee's ID
     * @param firstName first name from the employee record
     * @param lastName last name from the employee record
     * @param email e-mail address on file
     */
    public record VerifiedEmployee(int employeeId, String firstName, String lastName, String email) {
    }

    /**
     * Attempts to sign a user in.
     *
     * @param username the login name (case-insensitive)
     * @param password the password characters
     * @return the new session if the credentials are valid, otherwise an empty Optional
     * @throws SQLException if the database query fails
     */
    public Optional<AccountSession> authenticate(String username, char[] password) throws SQLException {
        // Reject absurdly long passwords up front so they cannot be used to make the server do expensive hashing work
        if (password.length > 128) {
            return Optional.empty();
        }

        // Look up the enabled account and, for employees, join their employee row to get a first name for greetings
        String sql = """
                SELECT a.password_salt, a.password_hash, a.account_role, a.employee_id, e.Fname
                FROM app_accounts a
                LEFT JOIN employees e ON a.employee_id = e.empID
                WHERE a.username = ? AND a.enabled = TRUE
                """;
        // Usernames are stored lower-case, so normalize before querying
        String normalized = normalizeUsername(username);
        // try-with-resources guarantees the connection and statement are closed
        try (var connection = DatabaseConnection.getConnection();
             var statement = connection.prepareStatement(sql)) {
            // Bind the username as a parameter (never concatenated) to prevent SQL injection
            statement.setString(1, normalized);
            try (var result = statement.executeQuery()) {
                if (result.next()) {
                    // Account found: verify the password against the stored salt and hash
                    if (!Passwords.matches(password, result.getBytes("password_salt"),
                            result.getBytes("password_hash"))) {
                        return Optional.empty();
                    }
                    // Convert the stored role text into the Role enum
                    var role = AccountSession.Role.valueOf(result.getString("account_role"));
                    var employeeId = result.getObject("employee_id", Integer.class);
                    // An employee-role account must be linked to a valid employee record
                    if (role == AccountSession.Role.EMPLOYEE && (employeeId == null || employeeId <= 0)) {
                        return Optional.empty();
                    }
                    // Tidy up the first name (it may contain stray whitespace in the database)
                    String firstName = result.getString("Fname");
                    if (firstName != null) {
                        firstName = firstName.strip();
                    }
                    return Optional.of(new AccountSession(normalized, role, employeeId, firstName));
                }
            }
        }
        // No account matched: still perform a dummy hash so failed logins for unknown users take about as long as real ones
        Passwords.matches(password, DUMMY_SALT, DUMMY_HASH);
        return Optional.empty();
    }

    /**
     * Creates a new account on behalf of a signed-in HR administrator.
     *
     * @param administrator the session of the user requesting the creation (must be HR_ADMIN)
     * @param username desired login name
     * @param role role to assign to the new account
     * @param employeeId employee to link (required for EMPLOYEE role, must be null for HR_ADMIN)
     * @param password the new account's password
     * @throws SQLException if the insert fails
     * @throws IllegalArgumentException if the caller is not an HR administrator or the data is invalid
     */
    public void createAccount(AccountSession administrator, String username, AccountSession.Role role,
                              Integer employeeId, char[] password) throws SQLException {
        // Authorization check: only HR administrators are allowed to create accounts this way
        if (administrator == null || administrator.role() != AccountSession.Role.HR_ADMIN) {
            throw new IllegalArgumentException("An HR administrator must sign in to create accounts.");
        }
        createAccount(username, role, employeeId, password);
    }

    /**
     * Verifies that a person who wants to self-register really is an existing employee.
     * The first name, last name and SSN must match one employee record; an optional
     * employee ID narrows the search when several people share the same details.
     *
     * @param firstName first name entered by the user
     * @param lastName last name entered by the user
     * @param ssn SSN in ###-##-#### format
     * @param employeeId optional employee ID (may be null)
     * @return the matched employee's details
     * @throws SQLException if the query fails
     * @throws IllegalArgumentException if no match, several matches, or the employee already has an account
     */
    public VerifiedEmployee verifyEmployeeForRegistration(
            String firstName, String lastName, String ssn, Integer employeeId) throws SQLException {
        // Trim the names; null becomes empty so validation below is uniform
        String cleanFirst = firstName == null ? "" : firstName.strip();
        String cleanLast = lastName == null ? "" : lastName.strip();
        if (cleanFirst.isEmpty() || cleanLast.isEmpty()) {
            throw new IllegalArgumentException("First name and last name are required.");
        }

        // SSN must follow the ###-##-#### pattern; the dashes are then removed for comparison with the database
        String rawSsn = ssn == null ? "" : ssn.strip();
        if (!rawSsn.matches("[0-9]{3}-[0-9]{2}-[0-9]{4}")) {
            throw new IllegalArgumentException("Enter SSN in XXX-XX-XXXX format (e.g. 123-45-6789).");
        }
        String normalizedSsn = rawSsn.replace("-", "");

        // An employee ID, if supplied, must be positive
        if (employeeId != null && employeeId <= 0) {
            throw new IllegalArgumentException("Enter a valid positive employee ID.");
        }

        // Case-insensitive match on names and SSN; also report whether the employee already owns an account. The optional ID filter is appended only when supplied.
        String sql = """
                SELECT e.empID, e.Fname, e.Lname, e.email,
                       EXISTS (SELECT 1 FROM app_accounts a WHERE a.employee_id = e.empID) AS has_account
                FROM employees e
                WHERE LOWER(TRIM(e.Fname)) = LOWER(?)
                  AND LOWER(TRIM(e.Lname)) = LOWER(?)
                  AND REPLACE(e.SSN, '-', '') = ?
                """ + (employeeId != null ? " AND e.empID = ?" : "");

        // Track the first match and count all matches so duplicates can be detected
        VerifiedEmployee matched = null;
        boolean hasAccount = false;
        int matchCount = 0;

        try (var connection = DatabaseConnection.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, cleanFirst);
            statement.setString(2, cleanLast);
            statement.setString(3, normalizedSsn);
            // Bind the parameters in the same order they appear in the SQL
            if (employeeId != null) {
                statement.setInt(4, employeeId);
            }

            try (var result = statement.executeQuery()) {
                while (result.next()) {
                    // Only keep the details of the first row; later rows are just counted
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

        // Validate the outcome: exactly one matching employee without an existing account is required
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

    /**
     * Registers a new employee account after verifying the person's identity.
     *
     * @param firstName first name for identity verification
     * @param lastName last name for identity verification
     * @param ssn SSN for identity verification
     * @param employeeId optional employee ID
     * @param username desired login name
     * @param password desired password
     * @throws SQLException if the database operation fails
     */
    public void registerEmployeeAccount(
            String firstName, String lastName, String ssn, Integer employeeId,
            String username, char[] password) throws SQLException {
        // Step 1: prove the person is an existing employee without an account
        VerifiedEmployee verified = verifyEmployeeForRegistration(firstName, lastName, ssn, employeeId);
        // Step 2: create the account linked to that employee
        createAccount(username, AccountSession.Role.EMPLOYEE, verified.employeeId(), password);
    }

    /**
     * Reports whether the test-registration feature has been switched on through the
     * EMS_ENABLE_TEST_REGISTRATION environment variable (off by default for safety).
     *
     * @return true if test registration is enabled
     */
    public boolean testRegistrationEnabled() {
        return "true".equalsIgnoreCase(System.getenv("EMS_ENABLE_TEST_REGISTRATION"));
    }

    /**
     * Creates an account without identity verification. This is meant only for
     * development and testing and is blocked unless test registration is enabled.
     *
     * @param username desired login name
     * @param role role for the account
     * @param employeeId linked employee ID (null for HR accounts)
     * @param password the password
     * @throws SQLException if the insert fails
     */
    public void registerTestAccount(String username, AccountSession.Role role, Integer employeeId,
                                    char[] password) throws SQLException {
        // Guard: refuse to run in a normal (production) configuration
        if (!testRegistrationEnabled()) {
            throw new IllegalStateException("Test account registration is disabled.");
        }
        createAccount(username, role, employeeId, password);
    }

    /**
     * Shared account-creation routine used by all public creation methods.
     * Package-private so only classes in this package can bypass the public checks.
     * Validates the username, password length and role/employee rules, then stores
     * only a salted hash of the password.
     *
     * @param username desired login name
     * @param role role to assign
     * @param employeeId linked employee ID or null
     * @param password the plain-text password
     * @throws SQLException if the insert fails for a reason other than a duplicate
     */
    void createAccount(String username, AccountSession.Role role, Integer employeeId, char[] password)
            throws SQLException {
        String normalized = normalizeUsername(username);
        // Username rules: lower-case letters, digits, period, underscore, hyphen; 1 to 64 characters
        if (!normalized.matches("[a-z0-9._-]{1,64}")) {
            throw new IllegalArgumentException("Use 1–64 letters, digits, periods, underscores, or hyphens for the username.");
        }
        // Password length rules (long passphrases are encouraged)
        if (password.length < 15 || password.length > 128) {
            throw new IllegalArgumentException("Use a password with 15–128 characters.");
        }
        // EMPLOYEE accounts need an employee ID; HR accounts must not have one
        if (role == AccountSession.Role.EMPLOYEE ? employeeId == null || employeeId <= 0 : employeeId != null) {
            throw new IllegalArgumentException("Employee accounts require a positive employee ID. HR accounts take no employee ID.");
        }

        String sql = """
                INSERT INTO app_accounts (username, password_salt, password_hash, account_role, employee_id)
                VALUES (?, ?, ?, ?, ?)
                """;
        // Create a new random salt and derive the hash; only these are stored, never the password itself
        byte[] salt = Passwords.newSalt();
        byte[] hash = Passwords.hash(password, salt);
        try (var connection = DatabaseConnection.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, normalized);
            statement.setBytes(2, salt);
            statement.setBytes(3, hash);
            statement.setString(4, role.name());
            // employeeId may be null, so setObject with an explicit type is used
            statement.setObject(5, employeeId, Types.INTEGER);
            statement.executeUpdate();
        } catch (SQLException e) {
            // MySQL error 1062 = duplicate key: the username or employee link already exists
            if (e.getErrorCode() == 1062) {
                throw new IllegalArgumentException(
                        "That username is already taken or this employee already has an account.");
            }
            throw e;
        } finally {
            // Always wipe the hash from memory, even if the insert failed
            Arrays.fill(hash, (byte) 0);
        }
    }

    /**
     * Converts a username to its canonical form (trimmed and lower-case) so
     * "Admin" and "admin " refer to the same account.
     *
     * @param username the raw username
     * @return the normalized username
     */
    private static String normalizeUsername(String username) {
        return username.strip().toLowerCase(Locale.ROOT);
    }
}
