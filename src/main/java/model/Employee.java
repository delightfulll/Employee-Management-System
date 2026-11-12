package model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Employee {

    private int empID;
    private String Fname;
    private String Lname;
    private String email;
    private LocalDate HireDate;
    private BigDecimal Salary;
    private String SSN;

    public Employee(int empID, String Fname, String Lname, String email,
                    LocalDate HireDate, BigDecimal Salary, String SSN) {
        this.empID = empID;
        this.Fname = Fname;
        this.Lname = Lname;
        this.email = email;
        this.HireDate = HireDate;
        this.Salary = Salary;
        this.SSN = SSN;
    }

    public int getEmpID() { return empID; }
    public String getFname() { return Fname; }
    public String getLname() { return Lname; }
    public String getEmail() { return email; }
    public LocalDate getHireDate() { return HireDate; }
    public BigDecimal getSalary() { return Salary; }
    public String getSSN() { return SSN; }
}