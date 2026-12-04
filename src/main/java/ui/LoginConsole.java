package ui;

import auth.AccountService;
import auth.AccountSession;

import java.io.Console;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Optional;

public final class LoginConsole {
    private final Console console;
    private final AccountService accounts;

    public LoginConsole(Console console, AccountService accounts) {
        this.console = console;
        this.accounts = accounts;
    }

    public Optional<AccountSession> open() {
        while (true) {
            console.printf("%nWelcome to the Employee Management System%n");
            console.printf("1. HR administrator%n2. Employee%n0. Exit%n");
            String choice = console.readLine("Choose your role: ");
            if (choice == null || choice.strip().equals("0")) {
                return Optional.empty();
            }
            AccountSession.Role role = switch (choice.strip()) {
                case "1" -> AccountSession.Role.HR_ADMIN;
                case "2" -> AccountSession.Role.EMPLOYEE;
                default -> null;
            };
            if (role == null) {
                console.printf("Choose an option from the menu.%n");
                continue;
            }
            var session = accountMenu(role);
            if (session.isPresent()) {
                return session;
            }
        }
    }

    private Optional<AccountSession> accountMenu(AccountSession.Role role) {
        while (true) {
            console.printf("%n%s%n", role == AccountSession.Role.HR_ADMIN ? "HR administrator" : "Employee");
            console.printf("1. Log in%n2. Create account%n0. Back%n");
            String choice = console.readLine("Choose an option: ");
            if (choice == null || choice.strip().equals("0")) {
                return Optional.empty();
            }
            switch (choice.strip()) {
                case "1" -> {
                    var session = signIn(role);
                    if (session.isPresent()) {
                        return session;
                    }
                }
                case "2" -> createAccount(role);
                default -> console.printf("Choose an option from the menu.%n");
            }
        }
    }

    private void createAccount(AccountSession.Role role) {
        if (!accounts.testRegistrationEnabled()) {
            console.printf("Account creation from this menu is available in test mode. Contact HR for an account.%n");
            return;
        }

        String username = console.readLine("New username (blank to cancel): ");
        if (username == null || username.isBlank()) {
            return;
        }
        Integer employeeId = null;
        if (role == AccountSession.Role.EMPLOYEE) {
            String id = console.readLine("Existing employee ID (blank to cancel): ");
            if (id == null || id.isBlank()) {
                return;
            }
            try {
                employeeId = Integer.valueOf(id.strip());
            } catch (NumberFormatException e) {
                console.printf("Enter a valid employee ID.%n");
                return;
            }
        }

        char[] password = console.readPassword("New password (15–128 characters): ");
        if (password == null) {
            return;
        }
        char[] confirmation = null;
        try {
            confirmation = console.readPassword("Confirm password: ");
            if (confirmation == null) {
                return;
            }
            if (!Arrays.equals(password, confirmation)) {
                console.printf("Passwords did not match.%n");
                return;
            }
            accounts.registerTestAccount(username, role, employeeId, password);
            console.printf("Account created. Choose Log in to sign in.%n");
        } catch (IllegalArgumentException | IllegalStateException e) {
            console.printf("%s%n", e.getMessage());
        } catch (SQLException e) {
            console.printf(
                    "Account creation failed. Check that the username is available, the employee ID exists if supplied, and the database user can insert into app_accounts.%n");
        } finally {
            Arrays.fill(password, '\0');
            if (confirmation != null) {
                Arrays.fill(confirmation, '\0');
            }
        }
    }

    private Optional<AccountSession> signIn(AccountSession.Role role) {
        for (int attempt = 0; attempt < 5; attempt++) {
            String username = console.readLine("Username (blank to go back): ");
            if (username == null || username.isBlank()) {
                return Optional.empty();
            }
            char[] password = console.readPassword("Password: ");
            if (password == null) {
                return Optional.empty();
            }

            try {
                Optional<AccountSession> session = accounts.authenticate(username, password);
                if (session.isPresent() && session.get().role() == role) {
                    return session;
                }
                console.printf("Invalid username or password for the selected role.%n");
            } catch (SQLException | IllegalStateException e) {
                console.printf("Sign-in is unavailable. Check database connectivity and account setup.%n");
                return Optional.empty();
            } finally {
                Arrays.fill(password, '\0');
            }
        }
        console.printf("Too many unsuccessful attempts. Returning to the account menu.%n");
        return Optional.empty();
    }
}
