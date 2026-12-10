package Views;

import java.time.LocalDate;
import java.util.Objects;

import Services.AuthService;
import Utilities.ValidationUtil;

public class ReaderProfileView {
    private final AuthService authService;
    private final LocalDate dob;
    private final String citizenId;
    private final String subscriptionPlanName;
    
    public ReaderProfileView() {
        this(new AuthService(), null, "", null);
    }

    public ReaderProfileView(AuthService authService, LocalDate dob, String citizenId) {
        this(authService, dob, citizenId, null);
    }

    public ReaderProfileView(
            AuthService authService, LocalDate dob, String citizenId, String subscriptionPlanName) {
        this.authService = Objects.requireNonNull(authService, "AuthService không được null");
        this.dob = dob;
        this.citizenId = citizenId;
        this.subscriptionPlanName = subscriptionPlanName;
    }

    public void displayReaderProfile() {
        authService.requireLoggedIn();
        authService.requireReader();

        System.out.println("Ngày sinh: " + ValidationUtil.displayDate(dob));
        System.out.println("Căn cước công dân: " + ValidationUtil.displayString(citizenId));
        System.out.println("Gói đăng ký: "
                + (subscriptionPlanName == null || subscriptionPlanName.isBlank()
                        ? "Miễn phí"
                        : subscriptionPlanName));
    }
}