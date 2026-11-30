package auth;

public record AccountSession(String username, Role role, Integer employeeId) {
    public enum Role {
        HR_ADMIN,
        EMPLOYEE
    }
}
