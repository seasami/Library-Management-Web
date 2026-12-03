package Views;

import java.util.Objects;
import java.util.Scanner;

import Services.AuthService;

public class SignupView {
    private final AuthService authService;
    private final Scanner input;

    public SignupView() {
        this(new AuthService(), new Scanner(System.in));
    }

    public SignupView(AuthService authService, Scanner input) {
        this.authService = Objects.requireNonNull(authService, "AuthService không được null");
        this.input = Objects.requireNonNull(input, "Input không được null");
    }
    
    public boolean displaySignUp() {
        System.out.println("Đăng ký tài khoản");
        System.out.print("Tên người dùng: ");
        String username = input.nextLine();
        System.out.print("Email: ");
        String email = input.nextLine();
        System.out.print("Mật khẩu: ");
        String password = input.nextLine();

        try {
            authService.registerReader(username, email, password);
            System.out.println("Đăng ký thành công.");
            return true;
        } catch (IllegalArgumentException | IllegalStateException exception) {
            Throwable cause = exception;
            while (cause.getCause() != null) {
                cause = cause.getCause();
            }
            String detail = cause == exception
                    ? exception.getMessage()
                    : cause.getMessage();
            System.out.println("Đăng ký thất bại: " + detail);
            return false;
        }
    }
}
