package reports;

import java.io.PrintStream;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

public abstract class ReportMenu {
    protected final ReportRepository reports;
    protected final Scanner input;
    protected final PrintStream output;

    protected ReportMenu(ReportRepository reports, Scanner input, PrintStream output) {
        this.reports = reports;
        this.input = input;
        this.output = output;
    }

    public final void run() {
        while (true) {
            showOptions();
            output.println("0. Back");
            output.print("Report: ");
            output.flush();
            if (!input.hasNextLine()) {
                return;
            }
            String choice = input.nextLine().strip();
            try {
                switch (choice) {
                    case "0" -> { return; }
                    case "1" -> showNewHires();
                    default -> showReport(choice);
                }
            } catch (NoSuchElementException e) {
                return;
            } catch (DateTimeParseException e) {
                output.println("Enter a valid date in the requested format.");
            } catch (SQLException e) {
                output.println("The database could not load the report.");
            }
        }
    }

    protected void showOptions() {
        output.println("1. New hires");
    }

    protected abstract void showReport(String choice) throws SQLException;

    private void showNewHires() throws SQLException {
        LocalDate start = LocalDate.parse(prompt("Start date (YYYY-MM-DD)"));
        LocalDate end = LocalDate.parse(prompt("End date (YYYY-MM-DD)"));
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

    protected final String prompt(String label) {
        output.print(label + ": ");
        output.flush();
        return input.nextLine().strip();
    }

    protected final void showEmptyMessage(List<?> rows) {
        if (rows.isEmpty()) {
            output.println("No matching records.");
        }
    }
}
