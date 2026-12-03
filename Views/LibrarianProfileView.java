package Views;

import Services.AuthService;
import Utilities.ValidationUtil;

public class LibrarianProfileView {
    private final AuthService authService;
    private final String warehouseCode;
    private final String workShift;

    public LibrarianProfileView() {
            this(new AuthService(), "", "");
        }
    public LibrarianProfileView(AuthService authService, String warehouseCode, String workShift) {
        this.authService = authService;
        this.warehouseCode = warehouseCode;
        this.workShift = workShift;
    }

    public void displayLibrarianProfile() {
        authService.requireLoggedIn();
        authService.requireLibrarian();

        System.out.println("Mã kho: " + ValidationUtil.displayString(warehouseCode));
        System.out.println("Ca làm việc: " + ValidationUtil.displayString(workShift));
    }
}