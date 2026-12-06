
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

    private LocalDate DOB;
    private String phone;

    private String emergencyContactName;
    private String emergencyContactMobile;

    private String streetAddress;
    private String city;
    private String state;
    private String zip;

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

    public void setFname(String Fname) { this.Fname = Fname; }
    public void setLname(String Lname) { this.Lname = Lname; }
    public void setEmail(String email) { this.email = email; }
    public void setHireDate(LocalDate HireDate) { this.HireDate = HireDate; }
    public void setSalary(BigDecimal Salary) { this.Salary = Salary; }
    public void setSSN(String SSN) { this.SSN = SSN; }

    public LocalDate getDOB() { return DOB; }
    public void setDOB(LocalDate DOB) { this.DOB = DOB; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmergencyContactName() { return emergencyContactName; }
    public void setEmergencyContactName(String emergencyContactName) {
        this.emergencyContactName = emergencyContactName;
    }

    public String getEmergencyContactMobile() { return emergencyContactMobile; }
    public void setEmergencyContactMobile(String emergencyContactMobile) {
        this.emergencyContactMobile = emergencyContactMobile;
    }

    public String getStreetAddress() { return streetAddress; }
    public void setStreetAddress(String streetAddress) {
        this.streetAddress = streetAddress;
    }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getZip() { return zip; }
    public void setZip(String zip) { this.zip = zip; }
}
