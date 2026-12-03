package Views;

import java.util.Objects;

import Services.AuthService;

public class LogoutView {
    private final AuthService authService;

    public LogoutView() {
        this(new AuthService());
    }

    public LogoutView(AuthService authService) {
        this.authService = Objects.requireNonNull(authService, "AuthService không được null");
    }

    public void displayLogout() {
        if (!authService.isLoggedIn()) {
            System.out.println("Bạn chưa đăng nhập.");
            return;
        }
        try {
            authService.logout();
            System.out.println("Đăng xuất thành công.");
        } catch (IllegalStateException exception) {
            System.out.println("Đăng xuất thất bại: " + exception.getMessage());
        }
    }

    public static void main(String[] args) {
        LogoutView logoutView = new LogoutView();
        logoutView.displayLogout();
    }
}
