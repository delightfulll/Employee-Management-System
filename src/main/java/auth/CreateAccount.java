package auth;

import java.io.Console;
import java.sql.SQLException;
import java.util.Arrays;

public final class CreateAccount {
    private CreateAccount() { }

    public static void main(String[] args) {
        if (args.length < 2 || args.length > 3) {
            System.out.println("Usage: auth.CreateAccount <username> <HR_ADMIN|EMPLOYEE> [employee ID]");
            return;
        }
        Console console = System.console();
        if (console == null) {
            System.out.println("Run account creation in an interactive terminal.");
            return;
        }

        char[] password = null;
        char[] confirmation = null;
        try {
            var role = AccountSession.Role.valueOf(args[1]);
            Integer employeeId = args.length == 3 ? Integer.valueOf(args[2]) : null;
            password = console.readPassword("New password: ");
            if (password == null) {
                return;
            }
            confirmation = console.readPassword("Confirm password: ");
            if (!Arrays.equals(password, confirmation)) {
                console.printf("Passwords did not match.%n");
                return;
            }
            new AccountService().createAccount(args[0], role, employeeId, password);
            console.printf("Account created.%n");
        } catch (IllegalArgumentException | IllegalStateException e) {
            console.printf("%s%n", e.getMessage());
        } catch (SQLException e) {
            console.printf("Account creation failed. Check the account table, username, and employee ID.%n");
        } finally {
            if (password != null) {
                Arrays.fill(password, '\0');
            }
            if (confirmation != null) {
                Arrays.fill(confirmation, '\0');
            }
        }
    }
}
