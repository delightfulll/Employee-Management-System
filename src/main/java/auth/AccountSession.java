package auth;

/**
 * Immutable record describing the currently signed-in user.
 *
 * A session is created by AccountService after a successful login and is passed to
 * screens so they can decide what to show (HR administrators and employees see
 * different features). Being a record, it is thread-safe and has no setters.
 *
 * @param username normalized (lower-case) login name
 * @param role the user's permission level
 * @param employeeId linked employee ID for EMPLOYEE accounts; null for HR_ADMIN accounts
 * @param firstName employee's first name used for greetings; may be null
 */
public record AccountSession(String username, Role role, Integer employeeId, String firstName) {
    // Convenience constructor for sessions where no first name is available
    public AccountSession(String username, Role role, Integer employeeId) {
        this(username, role, employeeId, null);
    }

    /**
     * Returns the name to show in the UI: the first name when available, otherwise the username.
     *
     * @return a non-blank display name
     */
    public String displayName() {
        return firstName != null && !firstName.isBlank() ? firstName : username;
    }

    /**
     * Permission levels supported by the application.
     * HR_ADMIN can manage all employees and accounts; EMPLOYEE can only access their own data.
     */
    public enum Role {
        HR_ADMIN,
        EMPLOYEE
    }
}
