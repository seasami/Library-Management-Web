package Controllers;

import Services.AuthService;
import Services.BookService;
import Services.BorrowingService;
import Views.BorrowView;

import java.util.Objects;
import java.util.Scanner;

public class MenuController {
    private final AuthService authService;
    private final Scanner input;
    private final AccountController accountController;
    private final BookController bookController;
    private final BorrowController borrowController;

    public MenuController() {
        this(new AuthService(), new Scanner(System.in));
    }

    public MenuController(AuthService authService, Scanner input) {
        this.authService = Objects.requireNonNull(authService, "AuthService không được null");
        this.input = Objects.requireNonNull(input, "Input không được null");
        this.accountController = new AccountController(this.authService, this.input);
        this.bookController =
                new BookController(this.authService, new BookService(), this.input);
        this.borrowController = new BorrowController(
                this.authService,
                new BorrowingService(this.authService),
                new BorrowView(this.input));
    }

    public void run() {
        while (true) {
            if (!authService.isLoggedIn()) {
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
            boolean canBorrow = "Reader".equalsIgnoreCase(role)
                    || "Librarian".equalsIgnoreCase(role);
            String[] options = canBorrow
                    ? new String[] {
                        "1. Danh mục tựa sách",
                        "2. Chức năng mượn/gia hạn",
                        "3. Hồ sơ cá nhân",
                        "4. Đăng xuất",
                        "0. Thoát"
                    }
                    : new String[] {
                        "1. Danh mục tựa sách",
                        "2. Hồ sơ cá nhân",
                        "3. Đăng xuất",
                        "0. Thoát"
                    };
            String action = readAction("\n=== MENU CHÍNH ===", options, canBorrow ? 4 : 3);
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
        while (true) {
            System.out.println(heading);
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

    public static void main(String[] args) {
        new MenuController().run();
    }
}
