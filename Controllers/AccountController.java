package Controllers;

import Models.Librarian;
import Models.Manager;
import Models.Reader;
import Models.User;
import Services.AuthService;
import Views.LibrarianProfileView;
import Views.LoginView;
import Views.LogoutView;
import Views.ManagerView;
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
    }

    public void run() {
        boolean running = true;
        while (running) {
            System.out.println("\n=== HỆ THỐNG QUẢN LÝ THƯ VIỆN ===");
            if (authService.isLoggedIn()) {
                System.out.println("Xin chào, " + authService.getCurrentUser().map(User::getUsername).orElse("Người dùng"));
                System.out.println("1. Đăng xuất");
                System.out.println("2. Xem hồ sơ cá nhân");
            } else {
                System.out.println("1. Đăng nhập");
                System.out.println("2. Đăng ký");
            }
            System.out.println("0. Thoát");
            System.out.print("Chọn chức năng: ");

            switch (input.nextLine().trim()) {
                case "1":
                    if (authService.isLoggedIn()) {
                        logoutView.displayLogout();
                    } else {
                        loginView.displayLogin();
                    }
                    break;
                case "2":
                    if (authService.isLoggedIn()) {
                        displayPersonalProfile();
                    } else {
                        boolean registered = signupView.displaySignUp();
                        if (registered) {
                            loginView.displayLogin();
                        }
                    }
                    break;
                case "0":
                    running = false;
                    System.out.println("Đã thoát chương trình.");
                    break;
                default:
                    System.out.println("Lựa chọn không hợp lệ. Vui lòng chọn lại.");
                    break;
            }
        }
    }

    private void displayPersonalProfile() {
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
                    Reader reader = authService.getCurrentReader().orElse(null);
                    new ReaderProfileView(
                            authService,
                            reader == null ? null : reader.getDob(),
                            reader == null ? null : reader.getCitizenId())
                            .displayReaderProfile();
                    break;
                case "Librarian":
                    Librarian librarian = authService.getCurrentLibrarian().orElse(null);
                    new LibrarianProfileView(
                            authService,
                            librarian == null ? null : librarian.getWarehouseCode(),
                            librarian == null ? null : librarian.getWorkShift())
                            .displayLibrarianProfile();
                    break;
                case "Manager":
                    Manager manager = authService.getCurrentManager().orElse(null);
                    new ManagerView(
                            authService,
                            manager == null ? null : manager.getEmployeeCode(),
                            manager == null ? null : manager.getOfficeLocation(),
                            manager == null || manager.getAppointedAt() == null
                                    ? null
                                    : manager.getAppointedAt().toString())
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

    public static void main(String[] args) {
        new AccountController().run();
    }
}