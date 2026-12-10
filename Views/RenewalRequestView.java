package Views;

import Models.BorrowDetail;
import Models.BorrowSlip;
import Models.RenewalRequest;
import Utilities.DateUtil;
import Utilities.ValidationUtil;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.Scanner;
import java.util.function.Supplier;

public class RenewalRequestView {
    public enum Decision {
        APPROVE,
        REJECT,
        CANCEL
    }

    private final Supplier<String> readLine;

    public RenewalRequestView() {
        this(new Scanner(System.in));
    }

    public RenewalRequestView(Scanner input) {
        this(Objects.requireNonNull(input, "Input không được null")::nextLine);
    }

    public RenewalRequestView(Supplier<String> readLine) {
        this.readLine = Objects.requireNonNull(readLine, "Input không được null");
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
                    formatDate(detail.getDueAt()),
                    detail.getRenewalCount());
        }
        int selectedIndex =
                readSelection(activeBorrows.size(), "Chọn bản sao cần gia hạn (0 để quay lại): ");
        return selectedIndex < 0 ? null : activeBorrows.get(selectedIndex);
    }

    public void displayReaderRenewalRequests(List<RenewalRequest> requests) {
        displayReaderRenewalRequests(null, requests);
    }

    public void displayReaderRenewalRequests(String bookTitle, List<RenewalRequest> requests) {
        if (requests.isEmpty()) {
            displayNoItems(bookTitle == null
                    ? "Bạn chưa có yêu cầu gia hạn nào."
                    : "Không có yêu cầu gia hạn cho tựa sách: " + bookTitle);
            return;
        }

        System.out.println(bookTitle == null
                ? "\n=== DANH SÁCH YÊU CẦU GIA HẠN ==="
                : "\n=== YÊU CẦU GIA HẠN: " + bookTitle + " ===");
        String[][] rows = new String[requests.size()][6];
        for (int index = 0; index < requests.size(); index++) {
            RenewalRequest request = requests.get(index);
            rows[index] = new String[] {
                String.valueOf(request.getRequestId()),
                request.getSlipId(),
                request.getCopyId(),
                request.getExtensionDays() + " ngày",
                displayRequestStatus(request.getRequestStatus()),
                formatDate(request.getRequestedAt())
            };
        }
        displayTable(
                new String[] {"Mã yêu cầu", "Mã phiếu", "Bản sao", "Gia hạn", "Trạng thái", "Ngày gửi"},
                rows);
        for (RenewalRequest request : requests) {
            if (request.getDecidedAt() != null || request.getDecidedBy() != null
                    || (request.getDecisionNote() != null
                    && !request.getDecisionNote().isBlank())) {
                System.out.printf(
                        "Yêu cầu #%d | Ngày xử lý: %s | Người xử lý: %s | Ghi chú: %s%n",
                        request.getRequestId(),
                        DateUtil.format(request.getDecidedAt()),
                        ValidationUtil.displayString(request.getDecidedBy()),
                        ValidationUtil.displayString(request.getDecisionNote()));
            }
        }
    }

    public String selectBorrowTitle(List<BorrowSlip> slips) {
        Set<String> titles = new LinkedHashSet<>();
        for (BorrowSlip slip : slips) {
            if (slip.getBookTitle() != null && !slip.getBookTitle().isBlank()) {
                titles.add(slip.getBookTitle());
            }
        }
        if (titles.isEmpty()) {
            displayNoItems("Bạn chưa có tựa sách nào trong danh sách mượn.");
            return null;
        }

        List<String> titleList = List.copyOf(titles);
        System.out.println("\n=== TỰA SÁCH TRONG DANH SÁCH MƯỢN ===");
        String[][] rows = new String[titleList.size()][2];
        for (int index = 0; index < titleList.size(); index++) {
            rows[index] = new String[] {
                String.valueOf(index + 1),
                titleList.get(index)
            };
        }
        displayTable(new String[] {"#", "Tựa sách"}, rows);
        int selectedIndex = readSelection(
                titleList.size(), "Chọn tựa sách cần xem yêu cầu gia hạn (0 để quay lại): ");
        return selectedIndex < 0 ? null : titleList.get(selectedIndex);
    }

    public Long selectRenewalRequestId(List<RenewalRequest> requests) {
        if (requests.isEmpty()) {
            displayNoItems("Không có yêu cầu gia hạn nào đang chờ xử lý.");
            return null;
        }

        System.out.println("\n=== YÊU CẦU GIA HẠN ĐANG CHỜ ===");
        String[][] rows = new String[requests.size()][6];
        for (int index = 0; index < requests.size(); index++) {
            RenewalRequest request = requests.get(index);
            rows[index] = new String[] {
                String.valueOf(index + 1),
                String.valueOf(request.getRequestId()),
                request.getSlipId(),
                request.getReaderId(),
                request.getCopyId(),
                request.getExtensionDays() + " ngày"
            };
        }
        displayTable(
                new String[] {"#", "Mã yêu cầu", "Mã phiếu", "Độc giả", "Bản sao", "Gia hạn"},
                rows);
        int selectedIndex =
                readSelection(requests.size(), "Chọn yêu cầu gia hạn (0 để quay lại): ");
        return selectedIndex < 0 ? null : requests.get(selectedIndex).getRequestId();
    }

    public Decision readDecision(long requestId) {
        while (true) {
            System.out.println("\nXử lý yêu cầu gia hạn " + requestId);
            System.out.println("\n1. Duyệt");
            System.out.println("2. Từ chối");
            System.out.println("0. Quay lại");
            System.out.print("Chọn xử lý: ");
            switch (readLine.get().trim()) {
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
            String value = readLine.get().trim();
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
        while (true) {
            System.out.print("Lý do từ chối (bắt buộc): ");
            String note = readLine.get().trim();
            try {
                ValidationUtil.requireText(note, "note", 500);
                return note;
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
            }
        }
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

    private int readSelection(int itemCount, String prompt) {
        while (true) {
            System.out.print(prompt);
            String value = readLine.get().trim();
            try {
                int selection = ValidationUtil.parseInteger(value, "selection");
                ValidationUtil.integerRange(selection, 0, itemCount, "selection");
                return selection == 0 ? -1 : selection - 1;
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
            }
        }
    }

    private static String displayRequestStatus(String status) {
        switch (status) {
            case "pending":
                return "Đang chờ";
            case "approved":
                return "Đã duyệt";
            case "reject":
                return "Từ chối";
            default:
                return status;
        }
    }

    private static String formatDate(LocalDateTime dateTime) {
        return dateTime == null ? "Chưa cập nhật" : DateUtil.format(dateTime.toLocalDate());
    }

    private static void displayTable(String[] headers, String[][] rows) {
        int[] widths = new int[headers.length];
        for (int column = 0; column < headers.length; column++) {
            widths[column] = headers[column].length();
            for (String[] row : rows) {
                widths[column] = Math.max(widths[column], row[column].length());
            }
        }
        printTableRow(headers, widths);
        for (String[] row : rows) {
            printTableRow(row, widths);
        }
    }

    private static void printTableRow(String[] values, int[] widths) {
        for (int column = 0; column < values.length; column++) {
            System.out.printf("| %-" + widths[column] + "s ", values[column]);
        }
        System.out.println("|");
    }
}
