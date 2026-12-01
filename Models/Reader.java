package Models;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Reader extends User {
    private LocalDate dob;
    private String citizenId;

    public Reader() {
    }

    public Reader(String userId, String roleId, LocalDateTime createdAt, String username, String email,
            String passwordHash, String fullName, String phone, String status, LocalDate dob,
            LocalDateTime updatedAt, String citizenId) {
        super(userId, roleId, createdAt, updatedAt, username, email, passwordHash, fullName, phone,
                status);
        this.dob = dob;
        this.citizenId = citizenId;
    }

    public LocalDate getDob() {
        return dob;
    }

    public void setDob(LocalDate dob) {
        this.dob = dob;
    }

    public String getCitizenId() {
        return citizenId;
    }

    public void setCitizenId(String citizenId) {
        this.citizenId = citizenId;
    }

}
