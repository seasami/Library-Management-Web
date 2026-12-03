package Views;

import java.time.LocalDate;
import java.util.Objects;

import Services.AuthService;
import Utilities.ValidationUtil;

public class ReaderProfileView {
    private final AuthService authService;
    private final LocalDate dob;
    private final String citizenId;
    
    public ReaderProfileView() {
        this(new AuthService(), null, "");
    }

    public ReaderProfileView(AuthService authService, LocalDate dob, String citizenId) {
        this.authService = Objects.requireNonNull(authService, "AuthService không được null");
        this.dob = dob;
        this.citizenId = citizenId;
    }

    public void displayReaderProfile() {
        authService.requireLoggedIn();
        authService.requireReader();

        System.out.println("Ngày sinh: " + ValidationUtil.displayDate(dob));
        System.out.println("Căn cước công dân: " + ValidationUtil.displayString(citizenId));
    }
}