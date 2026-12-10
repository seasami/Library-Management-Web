package Controllers;

import Models.User;
import Services.AuthService;
import Services.BookService;
import Services.BorrowingService;
import Services.UserNotificationService;

import java.util.Objects;
import java.util.Scanner;

public class MenuController {
    private final AuthService authService;
    private final Scanner input;
    private final AccountController accountController;
    private final BookController bookController;
    private final BorrowController borrowController;
    private final BorrowingService borrowingService;
    private final UserNotificationService notificationService;

    public MenuController() {
        this(new AuthService(), new Scanner(System.in));
    }

    public MenuController(AuthService authService, Scanner input) {
        this.authService = Objects.requireNonNull(authService, "AuthService không được null");
        this.input = Objects.requireNonNull(input, "Input không được null");
        this.accountController = new AccountController(this.authService, this.input);
        this.bookController =
                new BookController(this.authService, new BookService(), this.input);
        this.borrowingService = new BorrowingService(this.authService);
        this.notificationService = new UserNotificationService(this.authService);
        this.borrowController = new BorrowController(
                this.authService,
                this.borrowingService,
                this.input);
    }

    public void run() {
        try {
            borrowingService.processOverdueBorrowSlips();
        } catch (IllegalStateException exception) {
            System.out.println("Không thể kiểm tra phiếu mượn quá hạn: " + exception.getMessage());
        }

        String notificationsDisplayedForUser = null;
        while (true) {
            if (!authService.isLoggedIn()) {
                notificationsDisplayedForUser = null;
                String action = readAction(
                        "\n=== HỆ THỐNG QUẢN LÝ THƯ VIỆN ===",
                        new String[] {"1. Đăng nhập", "2. Đăng ký", "0. Thoát"},
                        2);
                switch (action) {
                    case "1":
                        accountController.login();
                        break;
                    case "2":
                        if (accountController.signUp()) {
                            accountController.login();
                        }
                        break;
                    case "0":
                        System.out.println("Đã thoát chương trình.");
                        return;
                    default:
                        throw new IllegalStateException("Lựa chọn menu không hợp lệ");
                }
                continue;
            }

            String role = authService.getCurrentRoleName()
                    .orElseThrow(() -> new IllegalStateException(
                            "Không thể xác định vai trò tài khoản"));
            User currentUser = authService.getCurrentUser()
                    .orElseThrow(() -> new IllegalStateException(
                            "Không tìm thấy tài khoản hiện tại"));
            if (!currentUser.getUserId().equals(notificationsDisplayedForUser)) {
                notificationsDisplayedForUser = currentUser.getUserId();
                try {
                    notificationService.displayUnreadNotifications();
                } catch (IllegalStateException exception) {
                    System.out.println("Không thể hiển thị thông báo: " + exception.getMessage());
                }
            }

            String username = currentUser.getUsername();
            String greeting = greeting(role, username);
            boolean restrictedReader = "Reader".equalsIgnoreCase(role)
                    && "restricted".equals(currentUser.getStatus());
            if (restrictedReader) {
                greeting += "\n" + restrictedReaderNotice();
                String action = readAction(
                        "\n=== MENU CHÍNH ===",
                        greeting,
                        new String[] {"1. Đăng xuất", "0. Thoát"},
                        1);
                if ("1".equals(action)) {
                    accountController.logout();
                } else {
                    System.out.println("Đã thoát chương trình.");
                    return;
                }
                continue;
            }

            boolean canBorrow = "Reader".equalsIgnoreCase(role)
                    || "Librarian".equalsIgnoreCase(role);
            String[] options = canBorrow
                    ? new String[] {
                        "1. Tra cứu tựa sách",
                        "2. Mượn & Gia hạn",
                        "3. Hồ sơ cá nhân",
                        "4. Đăng xuất",
                        "0. Thoát"
                    }
                    : new String[] {
                        "1. Tra cứu tựa sách",
                        "2. Hồ sơ cá nhân",
                        "3. Đăng xuất",
                        "0. Thoát"
                    };
            String action = readAction(
                    "\n=== MENU CHÍNH ===",
                    greeting,
                    options,
                    canBorrow ? 4 : 3);
            if (canBorrow) {
                switch (action) {
                    case "1":
                        bookController.run();
                        break;
                    case "2":
                        borrowController.run();
                        break;
                    case "3":
                        openProfileMenu();
                        break;
                    case "4":
                        accountController.logout();
                        break;
                    case "0":
                        System.out.println("Đã thoát chương trình.");
                        return;
                    default:
                        throw new IllegalStateException("Lựa chọn menu không hợp lệ");
                }
            } else {
                switch (action) {
                    case "1":
                        bookController.run();
                        break;
                    case "2":
                        openProfileMenu();
                        break;
                    case "3":
                        accountController.logout();
                        break;
                    case "0":
                        System.out.println("Đã thoát chương trình.");
                        return;
                    default:
                        throw new IllegalStateException("Lựa chọn menu không hợp lệ");
                }
            }
        }
    }

    private String restrictedReaderNotice() {
        try {
            String titles = String.join(
                    ", ", borrowingService.getCurrentReaderNeverReturnedBookTitles());
            if (titles.isBlank()) {
                return "Tài khoản của bạn đã bị hạn chế một số tính năng. "
                        + "Vui lòng liên hệ thủ thư để được hỗ trợ mở khóa.";
            }
            return "Tài khoản của bạn đã bị hạn chế một số tính năng. "
                    + "Cần trả lại sách: " + titles
                    + " để được mở khóa.";
        } catch (IllegalStateException exception) {
            System.out.println(
                    "Không thể tải danh sách sách chưa trả: " + exception.getMessage());
            return "Tài khoản của bạn đã bị hạn chế một số tính năng. "
                    + "Vui lòng trả sách chưa trả và liên hệ thủ thư để được mở khóa.";
        }
    }

    private void openProfileMenu() {
        while (true) {
            String action = readAction(
                    "\n=== HỒ SƠ CÁ NHÂN ===",
                    new String[] {
                        "1. Xem hồ sơ",
                        "2. Chỉnh sửa hồ sơ",
                        "0. Quay lại"
                    },
                    2);
            switch (action) {
                case "1":
                    accountController.displayPersonalProfile();
                    break;
                case "2":
                    accountController.editPersonalProfile();
                    break;
                case "0":
                    return;
                default:
                    throw new IllegalStateException("Lựa chọn hồ sơ không hợp lệ");
            }
        }
    }

    private String readAction(String heading, String[] options, int maximumAction) {
        return readAction(heading, null, options, maximumAction);
    }

    private String readAction(
            String heading, String greeting, String[] options, int maximumAction) {
        while (true) {
            System.out.println(heading);
            if (greeting != null) {
                System.out.println(greeting);
            }
            for (String option : options) {
                System.out.println(option);
            }
            System.out.print("Chọn chức năng: ");
            String action = input.nextLine().trim();
            if ("0".equals(action) || action.matches("[1-" + maximumAction + "]")) {
                return action;
            }
            System.out.println("Lựa chọn không hợp lệ. Vui lòng chọn lại.");
        }
    }

    private String greeting(String role, String username) {
        String title;
        if ("Reader".equalsIgnoreCase(role)) {
            title = "độc giả";
        } else if ("Librarian".equalsIgnoreCase(role)) {
            title = "thủ thư";
        } else if ("Manager".equalsIgnoreCase(role)) {
            title = "quản lý";
        } else {
            title = "người dùng";
        }
        return "Xin chào " + title + " " + username + "!";
    }

    public static void main(String[] args) {
        new MenuController().run();
    }
}
