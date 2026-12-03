package Views;

import Services.AuthService;

import java.util.Objects;
import java.util.Scanner;

public class LoginView {
    private final AuthService authService;
    private final Scanner input;

    public LoginView() {
        this(new AuthService(), new Scanner(System.in));
    }

    public LoginView(AuthService authService, Scanner input) {
        this.authService = Objects.requireNonNull(authService, "AuthService không được null");
        this.input = Objects.requireNonNull(input, "Input không được null");
    }

    public boolean displayLogin() {
        System.out.println("Đăng nhập vào hệ thống");
        System.out.print("Tên người dùng: ");
        String username = input.nextLine();
        System.out.print("Mật khẩu: ");
        String password = input.nextLine();

        try {
            authService.login(username, password);
            System.out.println("Đăng nhập thành công.");
            return true;
        } catch (IllegalArgumentException | IllegalStateException exception) {
            System.out.println("Đăng nhập thất bại: " + exception.getMessage());
            return false;
        }
    }
}