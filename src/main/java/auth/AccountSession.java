package auth;

public record AccountSession(String username, Role role, Integer employeeId, String firstName) {
    public AccountSession(String username, Role role, Integer employeeId) {
        this(username, role, employeeId, null);
    }

    public String displayName() {
        return firstName != null && !firstName.isBlank() ? firstName : username;
    }

    public enum Role {
        HR_ADMIN,
        EMPLOYEE
    }
}
