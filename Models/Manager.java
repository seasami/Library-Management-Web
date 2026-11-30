package Models;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Manager extends User {
    private String employeeCode;
    private String officeLocation;
    private LocalDate appointedAt;

    public Manager() {
    }

    public Manager(String userId, String roleId, LocalDateTime createdAt, String username, String email,
            String passwordHash, String fullName, String phone, String status, String employeeCode,
            String officeLocation, LocalDate appointedAt) {
        super(userId, roleId, createdAt, username, email, passwordHash, fullName, phone, status);
        this.employeeCode = employeeCode;
        this.officeLocation = officeLocation;
        this.appointedAt = appointedAt;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public void setEmployeeCode(String employeeCode) {
        this.employeeCode = employeeCode;
    }

    public String getOfficeLocation() {
        return officeLocation;
    }

    public void setOfficeLocation(String officeLocation) {
        this.officeLocation = officeLocation;
    }

    public LocalDate getAppointedAt() {
        return appointedAt;
    }

    public void setAppointedAt(LocalDate appointedAt) {
        this.appointedAt = appointedAt;
    }
}
