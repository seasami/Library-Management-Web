package Views;

import Models.BorrowDetail;
import Models.BorrowSlip;
import Models.RenewalRequest;
import Utilities.DateUtil;
import Utilities.ValidationUtil;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;
import java.util.Scanner;

public class BorrowView {
    public enum Decision {
        APPROVE,
        REJECT,
        CANCEL
    }

    private final Scanner input;

    public BorrowView() {
        this(new Scanner(System.in));
    }

    public BorrowView(Scanner input) {
        this.input = Objects.requireNonNull(input, "Input không được null");
    }

    public String readReaderAction() {
        return readMenuAction(
                "\n=== CHỨC NĂNG ĐỘC GIẢ ===",
                new String[] {
                    "1. Tạo yêu cầu gia hạn",
                    "0. Quay lại"
                },
                1);
    }

    public String readLibrarianAction() {
        return readMenuAction(
                "\n=== QUẢN LÝ MƯỢN SÁCH ===",
                new String[] {
                    "1. Duyệt/từ chối yêu cầu mượn",
                    "2. Xác nhận độc giả đã nhận sách",
                    "3. Duyệt/từ chối yêu cầu gia hạn",
                    "0. Quay lại"
                },
                3);
    }

    public boolean confirmBorrowRequest() {
        while (true) {
            System.out.println("\n1. Gửi yêu cầu mượn tựa sách này");
            System.out.println("0. Quay lại");
            System.out.print("Chọn chức năng: ");
            String action = input.nextLine().trim();
            if ("1".equals(action)) {
                return true;
            }
            if ("0".equals(action)) {
                return false;
            }
            System.out.println("Lựa chọn không hợp lệ. Vui lòng chọn lại.");
        }
    }

    public LocalDate readBorrowDate() {
        LocalDate today = DateUtil.today();
        LocalDate lastAllowedDate = DateUtil.addDays(today, 7);
        while (true) {
            System.out.printf(
                    "Ngày bắt đầu mượn (YYYY-MM-DD, Enter = hôm nay %s): ",
                    today);
            String value = input.nextLine().trim();
            if (value.isEmpty()) {
                return today;
            }
            try {
                LocalDate borrowDate = LocalDate.parse(value);
                if (!DateUtil.isWithinInclusiveRange(borrowDate, today, lastAllowedDate)) {
                    System.out.printf(
                            "Ngày mượn phải từ %s đến %s.%n", today, lastAllowedDate);
                    continue;
                }
                return borrowDate;
            } catch (DateTimeParseException exception) {
                System.out.println("Ngày không hợp lệ. Vui lòng nhập theo định dạng YYYY-MM-DD.");
            }
        }
    }

    public BorrowDetail selectActiveBorrow(List<BorrowDetail> activeBorrows) {
        if (activeBorrows.isEmpty()) {
            displayNoItems("Bạn hiện không có bản sao nào đủ điều kiện gửi yêu cầu gia hạn.");
            return null;
        }

        System.out.println("\n=== CÁC BẢN SAO ĐANG MƯỢN ===");
        for (int index = 0; index < activeBorrows.size(); index++) {
            BorrowDetail detail = activeBorrows.get(index);
            System.out.printf(
                    "%d. Phiếu: %s | Bản sao: %s | Hạn trả: %s | Số lần gia hạn: %d%n",
                    index + 1,
                    detail.getSlipId(),
                    detail.getCopyId(),
                    detail.getDueAt(),
                    detail.getRenewalCount());
        }
        int selectedIndex = readSelection(activeBorrows.size(), "Chọn bản sao cần gia hạn (0 để quay lại): ");
        return selectedIndex < 0 ? null : activeBorrows.get(selectedIndex);
    }

    public String selectBorrowSlipId(List<BorrowSlip> slips, String heading) {
        if (slips.isEmpty()) {
            displayNoItems("Không có phiếu mượn nào cần xử lý.");
            return null;
        }

        System.out.println("\n" + heading);
        for (int index = 0; index < slips.size(); index++) {
            BorrowSlip slip = slips.get(index);
            System.out.printf(
                    "%d. Phiếu: %s | Độc giả: %s | Ngày bắt đầu: %s | Trạng thái: %s%n",
                    index + 1,
                    slip.getSlipId(),
                    slip.getReaderId(),
                    slip.getBorrowedAt(),
                    slip.getSlipStatus());
        }
        int selectedIndex = readSelection(slips.size(), "Chọn phiếu cần xử lý (0 để quay lại): ");
        return selectedIndex < 0 ? null : slips.get(selectedIndex).getSlipId();
    }

    public Long selectRenewalRequestId(List<RenewalRequest> requests) {
        if (requests.isEmpty()) {
            displayNoItems("Không có yêu cầu gia hạn nào đang chờ xử lý.");
            return null;
        }

        System.out.println("\n=== YÊU CẦU GIA HẠN ĐANG CHỜ ===");
        for (int index = 0; index < requests.size(); index++) {
            RenewalRequest request = requests.get(index);
            System.out.printf(
                    "%d. Yêu cầu: %d | Phiếu: %s | Độc giả: %s | Bản sao: %s | Gia hạn: %d ngày%n",
                    index + 1,
                    request.getRequestId(),
                    request.getSlipId(),
                    request.getReaderId(),
                    request.getCopyId(),
                    request.getExtensionDays());
        }
        int selectedIndex = readSelection(
                requests.size(), "Chọn yêu cầu gia hạn (0 để quay lại): ");
        return selectedIndex < 0 ? null : requests.get(selectedIndex).getRequestId();
    }

    public Decision readDecision(String action) {
        while (true) {
            System.out.println("\n" + action);
            System.out.println("\n1. Duyệt");
            System.out.println("2. Từ chối");
            System.out.println("0. Quay lại");
            System.out.print("Chọn xử lý: ");
            switch (input.nextLine().trim()) {
                case "1":
                    return Decision.APPROVE;
                case "2":
                    return Decision.REJECT;
                case "0":
                    return Decision.CANCEL;
                default:
                    System.out.println("Lựa chọn không hợp lệ. Vui lòng chọn lại.");
                    break;
            }
        }
    }

    public int readExtensionDays() {
        while (true) {
            System.out.print("Số ngày muốn gia hạn: ");
            String value = input.nextLine().trim();
            try {
                int extensionDays = ValidationUtil.parseInteger(value, "extensionDays");
                ValidationUtil.integerRange(extensionDays, 1, Integer.MAX_VALUE, "extensionDays");
                return extensionDays;
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
            }
        }
    }

    public String readDecisionNote() {
        System.out.print("Lý do từ chối (có thể để trống): ");
        String note = input.nextLine().trim();
        return note.isEmpty() ? null : note;
    }

    public void displayBorrowSuccess(BorrowDetail detail) {
        displayBorrowSuccess(detail, null);
    }

    public void displayBorrowSuccess(BorrowDetail detail, LocalDate borrowDate) {
        System.out.println("Đã gửi yêu cầu mượn, chờ thủ thư duyệt.");
        System.out.println("Mã phiếu mượn: " + detail.getSlipId());
        System.out.println("Mã bản sao: " + detail.getCopyId());
        if (borrowDate != null) {
            System.out.println("Ngày bắt đầu mượn: " + borrowDate);
        }
        if (detail.getDueAt() != null) {
            System.out.println("Ngày đến hạn: " + detail.getDueAt());
        }
    }

    public void displayBorrowFailure(String message) {
        System.out.println("Không thể gửi yêu cầu mượn: " + message);
    }

    public void displayRenewalResult(RenewalRequest request) {
        System.out.println("Mã yêu cầu gia hạn: " + request.getRequestId());
        if ("pending".equals(request.getRequestStatus())) {
            System.out.println("Đã gửi yêu cầu gia hạn, chờ thủ thư xử lý.");
        } else {
            System.out.println("Yêu cầu gia hạn bị từ chối: " + request.getDecisionNote());
        }
    }

    public void displayOperationSuccess(String message) {
        System.out.println(message);
    }

    public void displayOperationFailure(String message, RuntimeException exception) {
        System.out.println(message + ": " + exception.getMessage());
    }

    public void displayNoItems(String message) {
        System.out.println(message);
    }

    private String readMenuAction(String heading, String[] options, int maximumAction) {
        while (true) {
            System.out.println(heading);
            for (String option : options) {
                System.out.println(option);
            }
            System.out.print("Chọn chức năng: ");
            String action = input.nextLine().trim();
            if ("0".equals(action)
                    || action.matches("[1-" + maximumAction + "]")) {
                return action;
            }
            System.out.println("Lựa chọn không hợp lệ. Vui lòng chọn lại.");
        }
    }

    private int readSelection(int itemCount, String prompt) {
        while (true) {
            System.out.print(prompt);
            String value = input.nextLine().trim();
            try {
                int selection = ValidationUtil.parseInteger(value, "selection");
                ValidationUtil.integerRange(selection, 0, itemCount, "selection");
                return selection == 0 ? -1 : selection - 1;
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
            }
        }
    }
}
