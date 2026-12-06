
package model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Domain model (plain data object) representing a single employee record.
 *
 * This class holds data only. It has no database or UI code, which keeps it
 * reusable by the DAO layer (persistence) and the UI layer (presentation) without
 * coupling those two layers to each other.
 *
 * The first seven fields are required when an employee is created; the remaining
 * fields (date of birth, phone, emergency contact, address) are optional profile
 * details that are filled in later (see CompleteProfileScreen).
 */
public class Employee {

    // ----- Core identity and employment fields (required at creation time) -----
    private int empID;
    private String Fname;
    private String Lname;
    private String email;
    private LocalDate HireDate;
    private BigDecimal Salary;
    private String SSN;

    // ----- Optional personal profile fields (completed after the record is created) -----
    private LocalDate DOB;
    private String phone;

    // Emergency contact details
    private String emergencyContactName;
    private String emergencyContactMobile;

    // Mailing address broken into its components
    private String streetAddress;
    private String city;
    private String state;
    private String zip;

    /**
     * Creates an employee with the required core fields. Optional profile fields
     * start as null and are populated through the setters.
     *
     * @param empID unique employee identifier (primary key in the database)
     * @param Fname first name
     * @param Lname last name
     * @param email work e-mail address
     * @param HireDate date the employee was hired
     * @param Salary current salary (BigDecimal avoids floating-point rounding errors with money)
     * @param SSN social security number
     */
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

    // ----- Getters / setters for the core fields -----
    // The employee ID is read-only: it is assigned by the database and never changed, so no setter exists.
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

    // ----- Getters / setters for optional profile fields -----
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
