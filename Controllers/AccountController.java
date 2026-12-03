package Controllers;

import Services.AuthService;
import Views.LoginView;
import Views.LogoutView;
import Views.SignupView;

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
                System.out.println("1. Đăng xuất");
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
                    if (!authService.isLoggedIn()) {
                        boolean registered = signupView.displaySignUp();
                        if (registered) {
                            loginView.displayLogin();
                        }
                    } else {
                        System.out.println("Lựa chọn không hợp lệ. Vui lòng chọn lại.");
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

    public static void main(String[] args) {
        new AccountController().run();
    }
}
