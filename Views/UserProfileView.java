package Views;

import java.util.Objects;
import Services.AuthService;

public class UserProfileView {
    private final AuthService authService;
    private final String username;
    private final String email;
    private final String role;
    private final String fullName;
    private final String phone;
    private final String status;

    public UserProfileView() {
        this(new AuthService(), "", "", "", "", "", "");
    }

    public UserProfileView(AuthService authService, String username, String email, String role, String fullName, String phone, String status) {
        this.authService = Objects.requireNonNull(authService, "AuthService không được null");
        this.username = username;
        this.email = email;
        this.role = role;
        this.fullName = fullName;
        this.phone = phone;
        this.status = status;
    }

    public void displayUserProfile() {
        if (!authService.isLoggedIn()) {
            System.out.println("Bạn cần đăng nhập để xem hồ sơ.");
            return;
        }

        System.out.println("\n=== THÔNG TIN TÀI KHOẢN ===");
        System.out.println("Tên đăng nhập: " + displayValue(username));
        System.out.println("Email: " + displayValue(email));
        System.out.println("Vai trò: " + displayValue(role));
        System.out.println("Họ và tên: " + displayValue(fullName));
        System.out.println("Số điện thoại: " + displayValue(phone));
        System.out.println("Trạng thái: " + displayValue(status));
    }

    private static String displayValue(String value) {
        return value == null || value.trim().isEmpty() ? "Chưa cập nhật" : value;
    }
}