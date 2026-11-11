
import dao.EmployeeDAO;
import model.Employee;
import java.time.LocalDate;

public class Main {

    public static void main(String[] args) {

        EmployeeDAO employeeDAO = new EmployeeDAO();

        System.out.println("===== EMPLOYEE SEARCH TESTS =====");

        // Test 1: Search by employee ID
        System.out.println("\nTest 1: Search by Employee ID");

        Employee employee1 = employeeDAO.getEmployeeByID(1);
        displayEmployee(employee1);

        // Test 2: Search by first and last name
        System.out.println("\nTest 2: Search by Name");

        Employee employee2 = employeeDAO.searchEmployeeByName(
            "Snoopy", "Beagle"
        );
        displayEmployee(employee2);

        // Test 3: Search by DOB
        System.out.println("\nTest 3: Search by Date of Birth");

        Employee employee3 = employeeDAO.searchEmployeeByDOB(
            LocalDate.of(1995, 2, 17)
        );
        displayEmployee(employee3);

        // Test 4: Search by SSN
        System.out.println("\nTest 4: Search by SSN");

        Employee employee4 = employeeDAO.searchEmployeeBySSN(
            "111-22-1111"
        );
        displayEmployee(employee4);
    }

    public static void displayEmployee(Employee employee) {

        if (employee != null) {
            System.out.println("Employee found!");
            System.out.println("ID: " + employee.getEmpID());
            System.out.println("Name: " + employee.getFname()
                    + " " + employee.getLname());
        } else {
            System.out.println("No matching employee found.");
        }
    }
}
