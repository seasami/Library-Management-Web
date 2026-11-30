package Models;

import java.time.LocalDateTime;

public class Librarian extends User {
    private String warehouseCode;
    private String workShift;

    public Librarian() {
    }

    public Librarian(String userId, String roleId, LocalDateTime createdAt, String username, String email,
            String passwordHash, String fullName, String phone, String status, String warehouseCode,
            String workShift) {
        super(userId, roleId, createdAt, username, email, passwordHash, fullName, phone, status);
        this.warehouseCode = warehouseCode;
        this.workShift = workShift;
    }

    public String getWarehouseCode() {
        return warehouseCode;
    }

    public void setWarehouseCode(String warehouseCode) {
        this.warehouseCode = warehouseCode;
    }

    public String getWorkShift() {
        return workShift;
    }

    public void setWorkShift(String workShift) {
        this.workShift = workShift;
    }
}
