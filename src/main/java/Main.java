
import dao.EmployeeDAO;
import model.Employee;

public class Main {

    public static void main(String[] args) {

        EmployeeDAO employeeDAO = new EmployeeDAO();

        int employeeID = 1;

        Employee employee = employeeDAO.getEmployeeByID(employeeID);

        if (employee == null) {
            System.out.println("Employee not found.");
            return;
        }

        String originalEmail = employee.getEmail();

        System.out.println("Original email: " + originalEmail);

        employee = new Employee(
            employee.getEmpID(),
            employee.getFname(),
            employee.getLname(),
            "test@example.com",
            employee.getHireDate(),
            employee.getSalary(),
            employee.getSSN()
        );

        boolean updated = employeeDAO.updateEmployee(employee);

        if (updated) {
            System.out.println("Employee updated successfully!");

            Employee updatedEmployee = employeeDAO.getEmployeeByID(employeeID);

            System.out.println("Updated email: " + updatedEmployee.getEmail());

            updatedEmployee = new Employee(
                updatedEmployee.getEmpID(),
                updatedEmployee.getFname(),
                updatedEmployee.getLname(),
                originalEmail,
                updatedEmployee.getHireDate(),
                updatedEmployee.getSalary(),
                updatedEmployee.getSSN()
            );

            boolean restored = employeeDAO.updateEmployee(updatedEmployee);

            if (restored) {
                System.out.println("Original email restored successfully!");
            }

        } else {
            System.out.println("Employee update failed.");
        }
    }
}
