package ui;

import dao.EmployeeDAO;
import model.Employee;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.function.Function;

public final class AddEmployeeForm {

    public static void run(Scanner input) {
        EmployeeDAO employeeDAO = new EmployeeDAO();

        try {
            System.out.println("Add an employee");
            Map<Integer, String> jobTitles = employeeDAO.getJobTitles();
            if (jobTitles.isEmpty()) {
                System.out.println("Add a job title to the database before adding an employee.");
                return;
            }

            addEmployee(input, employeeDAO, jobTitles);
        } catch (NoSuchElementException e) {
            System.out.println("Employee creation canceled because input ended.");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        } catch (SQLException e) {
            System.out.println("The database could not load job titles.");
        }
    }

    private static void addEmployee(Scanner input, EmployeeDAO employeeDAO, Map<Integer, String> jobTitles) {
        String firstName = readRequired(input, "First name");
        String lastName = readRequired(input, "Last name");
        String email = readRequired(input, "Email");
        LocalDate hireDate = readHireDate(input, null);
        BigDecimal salary = readSalary(input);
        LocalDate dob = readDateOfBirth(input, hireDate);
        String ssn = readSsn(input);
        int jobTitleID = readJobTitle(input, jobTitles);

        while (true) {
            Employee employee = new Employee(0, firstName, lastName, email, hireDate, salary, ssn);
            try {
                int employeeID = employeeDAO.addEmployee(employee, dob, jobTitleID);
                System.out.println("Employee added successfully. Employee ID: " + employeeID);
                return;
            } catch (SQLException e) {
                // Database messages can contain values from a rejected employee record.
                System.out.println("The database could not save the employee. Your answers are still available.");
            }

            System.out.println("1. First name    2. Last name      3. Email");
            System.out.println("4. Hire date     5. Salary         6. Date of birth");
            System.out.println("7. SSN           8. Job title");
            String choice = readValue(input, "Choose a field to edit, R to retry saving, or Q to cancel", value -> {
                String option = value.toUpperCase(Locale.ROOT);
                if (!option.matches("[1-8RQ]")) {
                    throw new IllegalArgumentException("Choose a field number, R, or Q.");
                }
                return option;
            });
            switch (choice) {
                case "1" -> firstName = readRequired(input, "First name");
                case "2" -> lastName = readRequired(input, "Last name");
                case "3" -> email = readRequired(input, "Email");
                case "4" -> hireDate = readHireDate(input, dob);
                case "5" -> salary = readSalary(input);
                case "6" -> dob = readDateOfBirth(input, hireDate);
                case "7" -> ssn = readSsn(input);
                case "8" -> jobTitleID = readJobTitle(input, jobTitles);
                case "R" -> {
                }
                case "Q" -> {
                    System.out.println("Employee creation canceled.");
                    return;
                }
            }
        }
    }

    private static LocalDate readHireDate(Scanner input, LocalDate dob) {
        return readValue(input, "Hire date (YYYY-MM-DD)", "Enter a hire date in YYYY-MM-DD format.", value -> {
            LocalDate date = LocalDate.parse(value);
            if (dob != null && date.isBefore(dob)) {
                throw new IllegalArgumentException("Hire date cannot be before the date of birth.");
            }
            return date;
        });
    }

    private static BigDecimal readSalary(Scanner input) {
        return readValue(input, "Salary", "Enter a numeric salary.", value -> {
            BigDecimal salary = new BigDecimal(value);
            if (salary.signum() < 0) {
                throw new IllegalArgumentException("Salary must be zero or greater.");
            }
            return salary;
        });
    }

    private static LocalDate readDateOfBirth(Scanner input, LocalDate hireDate) {
        return readValue(input, "Date of birth (YYYY-MM-DD)", "Enter a date of birth in YYYY-MM-DD format.", value -> {
            LocalDate dob = LocalDate.parse(value);
            if (dob.isAfter(LocalDate.now()) || dob.isAfter(hireDate)) {
                throw new IllegalArgumentException("Date of birth cannot be after today or the hire date.");
            }
            return dob;
        });
    }

    private static String readSsn(Scanner input) {
        return readValue(input, "SSN (XXX-XX-XXXX)", value -> {
            if (!value.matches("[0-9]{3}-[0-9]{2}-[0-9]{4}")) {
                throw new IllegalArgumentException("Enter SSN in XXX-XX-XXXX format (e.g. 123-45-6789).");
            }
            return value;
        });
    }

    private static int readJobTitle(Scanner input, Map<Integer, String> jobTitles) {
        System.out.println("Available job titles");
        jobTitles.forEach((id, title) -> System.out.println(id + " - " + title));
        return readValue(input, "Job title ID", "Enter a whole-number job title ID.", value -> {
            int jobTitleID = Integer.parseInt(value);
            if (!jobTitles.containsKey(jobTitleID)) {
                throw new IllegalArgumentException("Choose a job title ID from the list.");
            }
            return jobTitleID;
        });
    }

    private static <T> T readValue(Scanner input, String label, String formatError, Function<String, T> parse) {
        return readValue(input, label, value -> {
            try {
                return parse.apply(value);
            } catch (DateTimeParseException | NumberFormatException e) {
                throw new IllegalArgumentException(formatError);
            }
        });
    }

    private static <T> T readValue(Scanner input, String label, Function<String, T> parse) {
        while (true) {
            try {
                return parse.apply(readRequired(input, label));
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    private static String readRequired(Scanner input, String label) {
        while (true) {
            System.out.print(label + ": ");
            System.out.flush();
            String value = input.nextLine().strip();
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println(label + " is required.");
        }
    }
}
