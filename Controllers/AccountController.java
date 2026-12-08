package Controllers;

import Models.Librarian;
import Models.Manager;
import Models.Reader;
import Models.User;
import Services.AuthService;
import Utilities.DateUtil;
import Views.LibrarianProfileView;
import Views.LoginView;
import Views.LogoutView;
import Views.ManagerView;
import Views.ProfileEditView;
import Views.ReaderProfileView;
import Views.SignupView;
import Views.UserProfileView;

import java.util.Objects;
import java.util.Scanner;

public class AccountController {
    private final Scanner input;
    private final AuthService authService;
    private final LoginView loginView;
    private final SignupView signupView;
    private final LogoutView logoutView;
    private final ProfileEditView profileEditView;

    public AccountController() {
        this(new AuthService(), new Scanner(System.in));
    }

    public AccountController(AuthService authService, Scanner input) {
        Objects.requireNonNull(authService, "AuthService không được null");
        this.authService = authService;
        this.input = Objects.requireNonNull(input, "Input không được null");
        this.loginView = new LoginView(this.authService, input);
        this.signupView = new SignupView(this.authService, input);
        this.logoutView = new LogoutView(this.authService);
        this.profileEditView = new ProfileEditView(this.input);
    }

    public void run() {
        new MenuController(authService, input).run();
    }

    public void login() {
        loginView.displayLogin();
    }

    public boolean signUp() {
        return signupView.displaySignUp();
    }

    public void logout() {
        logoutView.displayLogout();
    }

    public void displayPersonalProfile() {
        if (!authService.isLoggedIn()) {
            System.out.println("Bạn cần đăng nhập để xem hồ sơ cá nhân.");
            return;
        }

        try {
            User user = authService.getCurrentUser().orElseThrow(
                    () -> new IllegalStateException("Không thể tải thông tin tài khoản"));
            String roleName = authService.getCurrentRoleName().orElse("Không xác định");

            new UserProfileView(
                    authService,
                    user.getUsername(),
                    user.getEmail(),
                    roleName,
                    user.getFullName(),
                    user.getPhone(),
                    user.getStatus()).displayUserProfile();

            switch (roleName) {
                case "Reader":
                    Reader reader = authService.getCurrentReader().orElseThrow(
                            () -> new IllegalStateException("Không tìm thấy hồ sơ độc giả"));
                    new ReaderProfileView(
                            authService,
                            reader.getDob(),
                            reader.getCitizenId(),
                            authService.getCurrentSubscriptionPlanName().orElse(null))
                            .displayReaderProfile();
                    break;
                case "Librarian":
                    Librarian librarian = authService.getCurrentLibrarian().orElseThrow(
                            () -> new IllegalStateException("Không tìm thấy hồ sơ thủ thư"));
                    new LibrarianProfileView(
                            authService,
                            librarian.getWarehouseCode(),
                            librarian.getWorkShift())
                            .displayLibrarianProfile();
                    break;
                case "Manager":
                    Manager manager = authService.getCurrentManager().orElseThrow(
                            () -> new IllegalStateException("Không tìm thấy hồ sơ quản lý"));
                    new ManagerView(
                            authService,
                            manager.getEmployeeCode(),
                            manager.getOfficeLocation(),
                            DateUtil.format(manager.getAppointedAt()))
                            .displayManagerProfile();
                    break;
                default:
                    System.out.println("Vai trò này chưa có thông tin hồ sơ bổ sung.");
                    break;
            }
        } catch (IllegalStateException exception) {
            System.out.println("Không thể xem hồ sơ cá nhân: " + exception.getMessage());
        }
    }

    public void editPersonalProfile() {
        try {
            User current = loadCurrentProfile();
            User updated = copyProfile(current);
            profileEditView.readUpdatedProfile(updated);
            if (sameProfile(current, updated)) {
                System.out.println("Hồ sơ không có thay đổi.");
                return;
            }
            authService.updateCurrentUserProfile(updated);
            System.out.println("Cập nhật hồ sơ thành công.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            System.out.println("Không thể cập nhật hồ sơ: " + exception.getMessage());
        }
    }

    private User loadCurrentProfile() {
        String roleName = authService.getCurrentRoleName()
                .orElseThrow(() -> new IllegalStateException("Cần đăng nhập để xem hồ sơ"));
        switch (roleName) {
            case "Reader":
                return authService.getCurrentReader().orElseThrow(
                        () -> new IllegalStateException("Không tìm thấy hồ sơ độc giả"));
            case "Librarian":
                return authService.getCurrentLibrarian().orElseThrow(
                        () -> new IllegalStateException("Không tìm thấy hồ sơ thủ thư"));
            case "Manager":
                return authService.getCurrentManager().orElseThrow(
                        () -> new IllegalStateException("Không tìm thấy hồ sơ quản lý"));
            default:
                throw new IllegalStateException("Vai trò tài khoản không được hỗ trợ");
        }
    }

    private static User copyProfile(User profile) {
        User copy;
        if (profile instanceof Reader) {
            Reader reader = (Reader) profile;
            copy = new Reader(
                    reader.getUserId(), reader.getRoleId(), reader.getCreatedAt(),
                    reader.getUsername(), reader.getEmail(), reader.getPasswordHash(),
                    reader.getFullName(), reader.getPhone(), reader.getStatus(),
                    reader.getDob(), reader.getUpdatedAt(), reader.getCitizenId());
        } else if (profile instanceof Librarian) {
            Librarian librarian = (Librarian) profile;
            copy = new Librarian(
                    librarian.getUserId(), librarian.getRoleId(), librarian.getCreatedAt(),
                    librarian.getUsername(), librarian.getEmail(), librarian.getPasswordHash(),
                    librarian.getFullName(), librarian.getPhone(), librarian.getStatus(),
                    librarian.getWarehouseCode(), librarian.getWorkShift());
        } else if (profile instanceof Manager) {
            Manager manager = (Manager) profile;
            copy = new Manager(
                    manager.getUserId(), manager.getRoleId(), manager.getCreatedAt(),
                    manager.getUsername(), manager.getEmail(), manager.getPasswordHash(),
                    manager.getFullName(), manager.getPhone(), manager.getStatus(),
                    manager.getEmployeeCode(), manager.getOfficeLocation(),
                    manager.getAppointedAt());
        } else {
            throw new IllegalArgumentException("Loại hồ sơ không được hỗ trợ");
        }
        copy.setUpdatedAt(profile.getUpdatedAt());
        return copy;
    }

    private static boolean sameProfile(User first, User second) {
        if (!Objects.equals(first.getUsername(), second.getUsername())
                || !Objects.equals(first.getEmail(), second.getEmail())
                || !Objects.equals(first.getFullName(), second.getFullName())
                || !Objects.equals(first.getPhone(), second.getPhone())) {
            return false;
        }
        if (first instanceof Reader && second instanceof Reader) {
            Reader firstReader = (Reader) first;
            Reader secondReader = (Reader) second;
            return Objects.equals(firstReader.getDob(), secondReader.getDob())
                    && Objects.equals(firstReader.getCitizenId(), secondReader.getCitizenId());
        }
        if (first instanceof Librarian && second instanceof Librarian) {
            Librarian firstLibrarian = (Librarian) first;
            Librarian secondLibrarian = (Librarian) second;
            return Objects.equals(
                            firstLibrarian.getWarehouseCode(), secondLibrarian.getWarehouseCode())
                    && Objects.equals(firstLibrarian.getWorkShift(), secondLibrarian.getWorkShift());
        }
        if (first instanceof Manager && second instanceof Manager) {
            Manager firstManager = (Manager) first;
            Manager secondManager = (Manager) second;
            return Objects.equals(firstManager.getEmployeeCode(), secondManager.getEmployeeCode())
                    && Objects.equals(firstManager.getOfficeLocation(), secondManager.getOfficeLocation())
                    && Objects.equals(firstManager.getAppointedAt(), secondManager.getAppointedAt());
        }
        return false;
    }

    public static void main(String[] args) {
        new MenuController().run();
    }
}