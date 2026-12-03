package Views;

import Services.AuthService;
import Utilities.ValidationUtil;

public class ManagerView {
    public final AuthService authService;
    private final String employeeCode;
    private final String officeLocation;
    private final String appointedAt;

    public ManagerView() {
        this(new AuthService(), "", "", "");
    }

    public ManagerView(AuthService authService, String employeeCode, String officeLocation, String appointedAt) {
        this.authService = authService;
        this.employeeCode = employeeCode;
        this.officeLocation = officeLocation;
        this.appointedAt = appointedAt;
    }

    public void displayManagerProfile() {
        authService.requireLoggedIn();
        authService.requireManager();

        System.out.println("Mã nhân viên: " + ValidationUtil.displayString(employeeCode));
        System.out.println("Vị trí công tác: " + ValidationUtil.displayString(officeLocation));
        System.out.println("Ngày bổ nhiệm: " + ValidationUtil.displayString(appointedAt));
    }
}