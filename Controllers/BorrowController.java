package Controllers;

import Models.BorrowSlip;
import Models.Book;
import Services.AuthService;
import Services.BookService;
import Services.BorrowingService;
import Services.UserNotificationService;
import Views.BorrowView;
import Views.RenewalRequestView;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Scanner;

public class BorrowController {
    private final AuthService authService;
    private final BookService bookService;
    private final BorrowingService borrowingService;
    private final UserNotificationService notificationService;
    private final BorrowView borrowView;
    private final RenewalRequestController renewalRequestController;

    public BorrowController(AuthService authService, BorrowingService borrowingService) {
        this(authService, borrowingService, new Scanner(System.in));
    }

    public BorrowController(
            AuthService authService,
            BorrowingService borrowingService,
            Scanner input) {
        this(authService, borrowingService, new BorrowView(input));
    }

    public BorrowController(
            AuthService authService,
            BorrowingService borrowingService,
            BorrowView borrowView) {
        this(authService, new BookService(), borrowingService, borrowView);
    }

    public BorrowController(
            AuthService authService,
            BookService bookService,
            BorrowingService borrowingService,
            BorrowView borrowView) {
        this.authService = Objects.requireNonNull(authService, "AuthService không được null");
        this.bookService = Objects.requireNonNull(bookService, "BookService không được null");
        this.borrowingService =
                Objects.requireNonNull(borrowingService, "BorrowingService không được null");
        this.notificationService = new UserNotificationService(this.authService);
        this.borrowView = Objects.requireNonNull(borrowView, "BorrowView không được null");
        this.renewalRequestController = new RenewalRequestController(
                this.borrowingService, new RenewalRequestView(this.borrowView::readInput));
    }

    public void borrowBook(String bookId) {
        try {
            Book book = bookService.findById(bookId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Không tìm thấy tựa sách: " + bookId));
            submitBorrowRequest(book);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            borrowView.displayBorrowFailure(exception.getMessage());
        }
    }

    private void createBorrowRequest() {
        try {
            authService.requireReader();
            Models.Reader reader = authService.getCurrentReader()
                    .orElseThrow(() -> new IllegalStateException(
                            "Không tìm thấy hồ sơ độc giả hiện tại"));
            List<Book> borrowableBooks = bookService.findBorrowableBooks(reader.getDob());
            Book selectedBook = borrowView.selectBorrowableBook(borrowableBooks);
            if (selectedBook == null) {
                return;
            }
            submitBorrowRequest(selectedBook);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            borrowView.displayBorrowFailure(exception.getMessage());
        }
    }

    private void submitBorrowRequest(Book book) {
        authService.requireReader();
        if (!borrowView.confirmBorrowRequest()) {
            return;
        }
        LocalDate borrowDate = borrowView.readBorrowDate();
        borrowingService.borrowBook(book.getBookId(), borrowDate);
        borrowView.displayBorrowSuccess(book.getTitle(), borrowDate);
    }

    public void run() {
        try {
            borrowingService.processOverdueBorrowSlips();
            notificationService.displayUnreadNotifications();
            String role = authService.getCurrentRoleName()
                    .orElseThrow(() -> new IllegalStateException(
                            "Cần đăng nhập để sử dụng chức năng này."));
            if ("Reader".equalsIgnoreCase(role)) {
                runReaderMenu();
            } else if ("Librarian".equalsIgnoreCase(role)) {
                runLibrarianMenu();
            } else {
                borrowView.displayOperationFailure(
                        "Chức năng Mượn & Gia hạn chỉ dành cho độc giả và thủ thư",
                        new IllegalStateException("Vai trò hiện tại không được hỗ trợ"));
            }
        } catch (IllegalStateException exception) {
            borrowView.displayOperationFailure(
                    "Không thể mở chức năng Mượn & Gia hạn", exception);
        }
    }

    private void runReaderMenu() {
        while (true) {
            switch (readReaderAction()) {
                case "1":
                    createBorrowRequest();
                    break;
                case "2":
                    displayReaderBorrowRequests();
                    break;
                case "3":
                    displayReaderBorrowSlipDetails();
                    break;
                case "4":
                    renewalRequestController.requestRenewal();
                    break;
                case "5":
                    renewalRequestController.displayReaderRenewalRequestsByTitle();
                    break;
                case "0":
                    return;
                default:
                    throw new IllegalStateException("Lựa chọn chức năng không hợp lệ");
            }
        }
    }

    private String readReaderAction() {
        return readMenuAction(
                "\n=== MƯỢN & GIA HẠN ===",
                new String[] {
                    "1. Tạo yêu cầu mượn",
                    "2. Xem danh sách yêu cầu mượn",
                    "3. Xem chi tiết phiếu mượn",
                    "4. Tạo yêu cầu gia hạn",
                    "5. Xem danh sách yêu cầu gia hạn theo tựa sách",
                    "0. Quay lại"
                },
                5);
    }

    private String readLibrarianAction() {
        return readMenuAction(
                "\n=== QUẢN LÝ MƯỢN & GIA HẠN ===",
                new String[] {
                    "1. Xem danh sách yêu cầu mượn",
                    "2. Xác nhận độc giả đã nhận sách",
                    "3. Xem danh sách yêu cầu gia hạn",
                    "4. Xác nhận trả sách",
                    "0. Quay lại"
                },
                4);
    }

    private String readMenuAction(String heading, String[] options, int maximumAction) {
        while (true) {
            System.out.println(heading);
            for (String option : options) {
                System.out.println(option);
            }
            System.out.print("Chọn chức năng: ");
            String action = borrowView.readInput();
            if ("0".equals(action)
                    || action.matches("[1-" + maximumAction + "]")) {
                return action;
            }
            System.out.println("Lựa chọn không hợp lệ. Vui lòng chọn lại.");
        }
    }

    private void displayReaderBorrowRequests() {
        try {
            List<BorrowSlip> requests = borrowingService.getCurrentReaderBorrowRequests();
            borrowView.displayReaderBorrowRequests(requests);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            borrowView.displayOperationFailure(
                    "Không thể tải danh sách yêu cầu mượn", exception);
        }
    }

    private void displayReaderBorrowSlipDetails() {
        try {
            List<BorrowSlip> slips = borrowingService.getCurrentReaderBorrowRequests();
            BorrowSlip selectedSlip = borrowView.selectReaderBorrowSlip(slips);
            if (selectedSlip != null) {
                borrowView.displayBorrowSlipDetails(selectedSlip);
            }
        } catch (IllegalArgumentException | IllegalStateException exception) {
            borrowView.displayOperationFailure(
                    "Không thể tải chi tiết phiếu mượn", exception);
        }
    }

    private void runLibrarianMenu() {
        while (true) {
            switch (readLibrarianAction()) {
                case "1":
                    reviewBorrowRequest();
                    break;
                case "2":
                    confirmBookDelivery();
                    break;
                case "3":
                    renewalRequestController.reviewRenewalRequest();
                    break;
                case "4":
                    confirmBookReturn();
                    break;
                case "0":
                    return;
                default:
                    throw new IllegalStateException("Lựa chọn chức năng không hợp lệ");
            }
        }
    }

    private void reviewBorrowRequest() {
        while (true) {
            try {
                List<BorrowSlip> pendingRequests =
                        borrowingService.getPendingBorrowRequests();
                String slipId = borrowView.selectBorrowSlipId(
                        pendingRequests, "=== YÊU CẦU MƯỢN ĐANG CHỜ ===");
                if (slipId == null) {
                    return;
                }

                BorrowView.Decision decision =
                        borrowView.readDecision("Xử lý yêu cầu mượn " + slipId);
                if (decision == BorrowView.Decision.APPROVE) {
                    borrowingService.approveBorrowRequest(slipId);
                    borrowView.displayOperationSuccess("Đã duyệt yêu cầu mượn: " + slipId);
                } else if (decision == BorrowView.Decision.REJECT) {
                    borrowingService.rejectBorrowRequest(
                            slipId, borrowView.readDecisionNote());
                    borrowView.displayOperationSuccess("Đã từ chối yêu cầu mượn: " + slipId);
                }
            } catch (IllegalArgumentException | IllegalStateException exception) {
                borrowView.displayOperationFailure(
                        "Không thể xử lý yêu cầu mượn", exception);
                return;
            }
        }
    }

    private void confirmBookDelivery() {
        while (true) {
            try {
                List<BorrowSlip> approvedRequests =
                        borrowingService.getApprovedBorrowRequests();
                String slipId = borrowView.selectBorrowSlipId(
                        approvedRequests, "=== PHIẾU ĐÃ DUYỆT, CHỜ GIAO SÁCH ===");
                if (slipId == null) {
                    return;
                }

                borrowingService.confirmBorrowed(slipId);
                borrowView.displayOperationSuccess(
                        "Đã xác nhận độc giả nhận sách cho phiếu: " + slipId);
            } catch (IllegalArgumentException | IllegalStateException exception) {
                borrowView.displayOperationFailure(
                        "Không thể xác nhận giao sách", exception);
                return;
            }
        }
    }

    private void confirmBookReturn() {
        while (true) {
            try {
                List<BorrowSlip> returnableSlips =
                        borrowingService.getReturnableBorrowSlips();
                BorrowSlip selectedSlip = borrowView.selectReturnableSlip(returnableSlips);
                if (selectedSlip == null || !borrowView.confirmReturn(selectedSlip)) {
                    return;
                }

                String condition = borrowView.readReturnCondition();
                if (condition == null) {
                    return;
                }
                borrowingService.returnBorrowSlip(
                        selectedSlip.getSlipId(), condition, null);
                borrowView.displayOperationSuccess(
                        "Đã xác nhận trả sách cho phiếu: " + selectedSlip.getSlipId());
            } catch (IllegalArgumentException | IllegalStateException exception) {
                borrowView.displayOperationFailure(
                        "Không thể xác nhận trả sách", exception);
                return;
            }
        }
    }

    public static void main(String[] args) {
        new MenuController().run();
    }
}