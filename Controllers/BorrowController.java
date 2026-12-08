package Controllers;

import Models.BorrowDetail;
import Models.BorrowSlip;
import Models.RenewalRequest;
import Services.AuthService;
import Services.BorrowingService;
import Views.BorrowView;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public class BorrowController {
    private final AuthService authService;
    private final BorrowingService borrowingService;
    private final BorrowView borrowView;

    public BorrowController(AuthService authService, BorrowingService borrowingService) {
        this(authService, borrowingService, new BorrowView());
    }

    public BorrowController(
            AuthService authService,
            BorrowingService borrowingService,
            BorrowView borrowView) {
        this.authService = Objects.requireNonNull(authService, "AuthService không được null");
        this.borrowingService =
                Objects.requireNonNull(borrowingService, "BorrowingService không được null");
        this.borrowView = Objects.requireNonNull(borrowView, "BorrowView không được null");
    }

    public void borrowBook(String bookId) {
        try {
            authService.requireReader();
            if (!borrowView.confirmBorrowRequest()) {
                return;
            }
            LocalDate borrowDate = borrowView.readBorrowDate();
            BorrowDetail detail = borrowingService.borrowBook(bookId, borrowDate);
            borrowView.displayBorrowSuccess(detail, borrowDate);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            borrowView.displayBorrowFailure(exception.getMessage());
        }
    }

    public void run() {
        try {
            String role = authService.getCurrentRoleName()
                    .orElseThrow(() -> new IllegalStateException(
                            "Cần đăng nhập để sử dụng chức năng này."));
            if ("Reader".equalsIgnoreCase(role)) {
                runReaderMenu();
            } else if ("Librarian".equalsIgnoreCase(role)) {
                runLibrarianMenu();
            } else {
                borrowView.displayOperationFailure(
                        "Chức năng mượn/gia hạn chỉ dành cho độc giả và thủ thư",
                        new IllegalStateException("Vai trò hiện tại không được hỗ trợ"));
            }
        } catch (IllegalStateException exception) {
            borrowView.displayOperationFailure(
                    "Không thể mở chức năng mượn/gia hạn", exception);
        }
    }

    private void runReaderMenu() {
        while (true) {
            switch (readReaderAction()) {
                case "1":
                    borrowBook(borrowView.readBookId());
                    break;
                case "2":
                    displayReaderBorrowRequests();
                    break;
                case "3":
                    requestRenewal();
                    break;
                case "4":
                    displayReaderRenewalRequests();
                    break;
                case "5":
                    displayReaderBorrowSlipDetails();
                    break;
                case "0":
                    return;
                default:
                    throw new IllegalStateException("Lựa chọn chức năng độc giả không hợp lệ");
            }
        }
    }

    private String readReaderAction() {
        return readMenuAction(
                "\n=== CHỨC NĂNG ĐỘC GIẢ ===",
                new String[] {
                    "1. Tạo yêu cầu mượn",
                    "2. Xem danh sách yêu cầu mượn",
                    "3. Tạo yêu cầu gia hạn",
                    "4. Xem danh sách yêu cầu gia hạn",
                    "5. Xem chi tiết phiếu mượn",
                    "0. Thoát"
                },
                5);
    }

    private String readLibrarianAction() {
        return readMenuAction(
                "\n=== QUẢN LÝ MƯỢN SÁCH ===",
                new String[] {
                    "1. Xem danh sách yêu cầu mượn",
                    "2. Xác nhận độc giả đã nhận sách",
                    "3. Xem danh sách yêu cầu gia hạn",
                    "0. Thoát"
                },
                3);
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

    private void displayReaderRenewalRequests() {
        try {
            List<RenewalRequest> requests =
                    borrowingService.getCurrentReaderRenewalRequests();
            borrowView.displayReaderRenewalRequests(requests);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            borrowView.displayOperationFailure(
                    "Không thể tải danh sách yêu cầu gia hạn", exception);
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
                    reviewRenewalRequest();
                    break;
                case "0":
                    return;
                default:
                    throw new IllegalStateException("Lựa chọn chức năng thủ thư không hợp lệ");
            }
        }
    }

    private void requestRenewal() {
        try {
            List<BorrowDetail> activeBorrows =
                    borrowingService.getCurrentReaderActiveBorrows();
            BorrowDetail selectedBorrow = borrowView.selectActiveBorrow(activeBorrows);
            if (selectedBorrow == null) {
                return;
            }

            int extensionDays = borrowView.readExtensionDays();
            RenewalRequest request = borrowingService.requestRenewal(
                    selectedBorrow.getCopyId(), extensionDays);
            borrowView.displayRenewalResult(request);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            borrowView.displayOperationFailure(
                    "Không thể tạo yêu cầu gia hạn", exception);
        }
    }

    private void reviewBorrowRequest() {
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
        }
    }

    private void confirmBookDelivery() {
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
        }
    }

    private void reviewRenewalRequest() {
        try {
            List<RenewalRequest> pendingRequests =
                    borrowingService.getPendingRenewalRequests();
            Long requestId = borrowView.selectRenewalRequestId(pendingRequests);
            if (requestId == null) {
                return;
            }

            BorrowView.Decision decision =
                    borrowView.readDecision("Xử lý yêu cầu gia hạn " + requestId);
            if (decision == BorrowView.Decision.APPROVE) {
                borrowingService.approveRenewalRequest(requestId);
                borrowView.displayOperationSuccess(
                        "Đã duyệt yêu cầu gia hạn: " + requestId);
            } else if (decision == BorrowView.Decision.REJECT) {
                borrowingService.rejectRenewalRequest(
                        requestId, borrowView.readDecisionNote());
                borrowView.displayOperationSuccess(
                        "Đã từ chối yêu cầu gia hạn: " + requestId);
            }
        } catch (IllegalArgumentException | IllegalStateException exception) {
            borrowView.displayOperationFailure(
                    "Không thể xử lý yêu cầu gia hạn", exception);
        }
    }

    public static void main(String[] args) {
        new MenuController().run();
    }
}