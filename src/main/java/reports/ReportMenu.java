package reports;

import java.io.PrintStream;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Base class for the text-based (console) report menus.
 *
 * Template Method pattern: run() is final and defines the fixed menu loop
 * (show options, read a choice, run a report, handle errors). Subclasses only
 * supply the options and reports that are specific to their role (HR or
 * employee) by overriding showOptions() and showReport(). The "New hires" report is
 * common to every role, so it is implemented here once.
 */
public abstract class ReportMenu {
    // Data source for the reports (an interface, so this class does not depend on MySQL)
    protected final ReportRepository reports;
    // Console input and output streams, injected so the menu can be tested without a real console
    protected final Scanner input;
    protected final PrintStream output;

    /**
     * Creates a menu.
     *
     * @param reports where report data is read from
     * @param input source of the user's typed choices
     * @param output where menu text and results are printed
     */
    protected ReportMenu(ReportRepository reports, Scanner input, PrintStream output) {
        this.reports = reports;
        this.input = input;
        this.output = output;
    }

    /**
     * Runs the menu loop until the user chooses Back or input ends.
     * Declared final so subclasses cannot change the overall flow.
     * Errors are reported to the user rather than crashing the program.
     */
    public final void run() {
        while (true) {
            // Show the role-specific options, then the common Back option
            showOptions();
            output.println("0. Back");
            output.print("Report: ");
            output.flush();
            // Stop when the input stream is closed
            if (!input.hasNextLine()) {
                return;
            }
            // Read and clean the user's choice
            String choice = input.nextLine().strip();
            try {
                switch (choice) {
                    // 0 = leave the menu, 1 = common report, anything else is delegated to the subclass
                    case "0" -> { return; }
                    case "1" -> showNewHires();
                    default -> showReport(choice);
                }
            } catch (NoSuchElementException e) {
                // Input ran out in the middle of a prompt: leave quietly
                return;
            } catch (DateTimeParseException e) {
                // The user typed a date in the wrong format
                output.println("Enter a valid date in the requested format.");
            } catch (SQLException e) {
                // A database failure should not crash the menu
                output.println("The database could not load the report.");
            }
        }
    }

    /**
     * Prints the menu options. Subclasses override this, call super first to keep
     * the shared "New hires" option, then add their own options.
     */
    protected void showOptions() {
        output.println("1. New hires");
    }

    /**
     * Runs a report chosen by a subclass-specific menu option.
     *
     * @param choice the text the user typed
     * @throws SQLException if loading the report fails
     */
    protected abstract void showReport(String choice) throws SQLException;

    /**
     * "New hires" report (shared by all roles): asks for a date range and prints the matches.
     *
     * @throws SQLException if the query fails
     */
    private void showNewHires() throws SQLException {
        LocalDate start = LocalDate.parse(prompt("Start date (YYYY-MM-DD)"));
        LocalDate end = LocalDate.parse(prompt("End date (YYYY-MM-DD)"));
        // Validate that the dates are in a sensible order
        if (end.isBefore(start)) {
            output.println("The end date must be on or after the start date.");
            return;
        }
        List<ReportRepository.NewHire> hires = reports.newHires(start, end);
        showEmptyMessage(hires);
        for (var hire : hires) {
            output.printf("%s | %s %s | %s | %s%n",
                    hire.hireDate(), hire.firstName(), hire.lastName(), hire.jobTitle(), hire.division());
        }
    }

    /**
     * Prints a label and reads one trimmed line of input.
     *
     * @param label the prompt text
     * @return what the user typed
     */
    protected final String prompt(String label) {
        output.print(label + ": ");
        output.flush();
        return input.nextLine().strip();
    }

    /**
     * Prints a message when a report has no rows.
     *
     * @param rows the report rows
     */
    protected final void showEmptyMessage(List<?> rows) {
        if (rows.isEmpty()) {
            output.println("No matching records.");
        }
    }
}
