package Views;

import Models.Book;
import Models.BorrowSlip;
import Utilities.DateUtil;
import Utilities.ValidationUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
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

    public String readInput() {
        return input.nextLine().trim();
    }

    public Book selectBorrowableBook(List<Book> books) {
        if (books.isEmpty()) {
            displayNoItems("Hiện không có tựa sách nào có thể mượn.");
            return null;
        }

        System.out.println("\n=== CÁC TỰA SÁCH CÓ THỂ MƯỢN ===");
        String[][] rows = new String[books.size()][4];
        for (int index = 0; index < books.size(); index++) {
            Book book = books.get(index);
            rows[index] = new String[] {
                String.valueOf(index + 1),
                ValidationUtil.displayString(book.getBookId()),
                ValidationUtil.displayString(book.getTitle()),
                String.valueOf(book.getAvailableCopies())
            };
        }
        displayTable(
                new String[] {"#", "Mã tựa sách", "Tên tựa sách", "Bản sao có sẵn"},
                rows);
        int selectedIndex =
                readSelection(books.size(), "Chọn tựa sách muốn mượn (0 để quay lại): ");
        return selectedIndex < 0 ? null : books.get(selectedIndex);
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

    public void displayReaderBorrowRequests(List<BorrowSlip> slips) {
        if (slips.isEmpty()) {
            displayNoItems("Bạn chưa có yêu cầu mượn nào.");
            return;
        }

        System.out.println("\n=== DANH SÁCH PHIẾU MƯỢN ===");
        String[][] rows = new String[slips.size()][5];
        for (int index = 0; index < slips.size(); index++) {
            BorrowSlip slip = slips.get(index);
            rows[index] = new String[] {
                slip.getSlipId(),
                ValidationUtil.displayString(slip.getBookTitle()),
                formatDate(slip.getBorrowedAt()),
                formatDate(returnDate(slip)),
                displaySlipStatus(slip.getSlipStatus())
            };
        }
        displayTable(
                new String[] {"Mã phiếu", "Tựa sách", "Ngày mượn", "Ngày trả", "Trạng thái"},
                rows);
        for (BorrowSlip slip : slips) {
            if (slip.getReviewBy() != null) {
                System.out.println("Người xử lý: " + slip.getReviewBy());
            }
            if (slip.getNote() != null && !slip.getNote().isBlank()) {
                System.out.println("Ghi chú: " + slip.getNote());
            }
        }
    }

    public LocalDate readBorrowDate() {
        LocalDate today = DateUtil.today();
        LocalDate lastAllowedDate = DateUtil.addDays(today, 7);
        while (true) {
            System.out.printf(
                    "Ngày bắt đầu mượn (YYYY-MM-DD, Enter = hôm nay %s): ",
                    DateUtil.format(today));
            String value = input.nextLine().trim();
            if (value.isEmpty()) {
                return today;
            }
            try {
                LocalDate borrowDate = LocalDate.parse(value);
                if (!DateUtil.isWithinInclusiveRange(borrowDate, today, lastAllowedDate)) {
                    System.out.printf(
                            "Ngày mượn phải từ %s đến %s.%n",
                            DateUtil.format(today), DateUtil.format(lastAllowedDate));
                    continue;
                }
                return borrowDate;
            } catch (DateTimeParseException exception) {
                System.out.println("Ngày không hợp lệ. Vui lòng nhập theo định dạng YYYY-MM-DD.");
            }
        }
    }

    public String selectBorrowSlipId(List<BorrowSlip> slips, String heading) {
        if (slips.isEmpty()) {
            displayNoItems("Không có phiếu mượn nào cần xử lý.");
            return null;
        }

        System.out.println("\n" + heading);
        String[][] rows = new String[slips.size()][5];
        for (int index = 0; index < slips.size(); index++) {
            BorrowSlip slip = slips.get(index);
            rows[index] = new String[] {
                String.valueOf(index + 1),
                slip.getSlipId(),
                slip.getReaderId(),
                formatDate(slip.getBorrowedAt()),
                displaySlipStatus(slip.getSlipStatus())
            };
        }
        displayTable(
                new String[] {"#", "Mã phiếu", "Độc giả", "Ngày mượn", "Trạng thái"},
                rows);
        int selectedIndex = readSelection(slips.size(), "Chọn phiếu cần xử lý (0 để quay lại): ");
        return selectedIndex < 0 ? null : slips.get(selectedIndex).getSlipId();
    }

    public BorrowSlip selectReturnableSlip(List<BorrowSlip> slips) {
        if (slips.isEmpty()) {
            displayNoItems("Không có phiếu mượn nào cần xác nhận trả.");
            return null;
        }

        System.out.println("\n=== PHIẾU MƯỢN CHỜ XÁC NHẬN TRẢ ===");
        String[][] rows = new String[slips.size()][7];
        for (int index = 0; index < slips.size(); index++) {
            BorrowSlip slip = slips.get(index);
            long daysOverdue = daysOverdue(slip);
            rows[index] = new String[] {
                String.valueOf(index + 1),
                slip.getSlipId(),
                slip.getReaderId(),
                ValidationUtil.displayString(slip.getBookTitle()),
                formatDate(slip.getDueAt()),
                displaySlipStatus(slip.getSlipStatus()),
                daysOverdue == 0 ? "-" : String.valueOf(daysOverdue)
            };
        }
        displayTable(
                new String[] {
                    "#", "Mã phiếu", "Độc giả", "Tựa sách", "Hạn trả", "Trạng thái", "Quá hạn (ngày)"
                },
                rows);
        int selectedIndex =
                readSelection(slips.size(), "Chọn phiếu cần xác nhận trả (0 để quay lại): ");
        return selectedIndex < 0 ? null : slips.get(selectedIndex);
    }

    public boolean confirmReturn(BorrowSlip slip) {
        long daysOverdue = daysOverdue(slip);
        if (daysOverdue > 0) {
            System.out.printf(
                    "Phiếu %s đã quá hạn %d ngày.%n", slip.getSlipId(), daysOverdue);
            System.out.printf("1. Xác nhận trả sách quá hạn (%d ngày)%n", daysOverdue);
        } else {
            System.out.println("1. Xác nhận độc giả đã trả sách");
        }
        System.out.println("0. Quay lại");
        while (true) {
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

    public String readReturnCondition() {
        while (true) {
            System.out.println("\nĐánh giá tình trạng sách sau khi trả:");
            System.out.println("1. Tốt");
            System.out.println("2. Hư hỏng");
            System.out.println("3. Mất");
            System.out.println("0. Hủy xác nhận");
            System.out.print("Chọn tình trạng: ");
            switch (input.nextLine().trim()) {
                case "1":
                    return "good";
                case "2":
                    return "damaged";
                case "3":
                    return "lost";
                case "0":
                    return null;
                default:
                    System.out.println("Lựa chọn không hợp lệ. Vui lòng chọn lại.");
            }
        }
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

    public String readDecisionNote() {
        while (true) {
            System.out.print("Lý do từ chối (bắt buộc): ");
            String note = input.nextLine().trim();
            try {
                ValidationUtil.requireText(note, "note", 500);
                return note;
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
            }
        }
    }

    public void displayBorrowSlipDetails(BorrowSlip slip) {
        System.out.println("\n=== CHI TIẾT PHIẾU MƯỢN ===");
        System.out.println("Mã phiếu: " + slip.getSlipId());
        System.out.println("Tên tựa sách: " + ValidationUtil.displayString(slip.getBookTitle()));
        System.out.println("Ngày mượn: " + formatDate(slip.getBorrowedAt()));
        System.out.println("Ngày trả: " + formatDate(returnDate(slip)));
        if (slip.getReturnedAt() != null && slip.getDueAt() != null) {
            System.out.println("Hạn trả: " + formatDate(slip.getDueAt()));
        }
        System.out.println("Trạng thái: " + displaySlipStatus(slip.getSlipStatus()));
        if (slip.getNote() != null && !slip.getNote().isBlank()) {
            System.out.println("Ghi chú: " + slip.getNote());
        }
    }

    public BorrowSlip selectReaderBorrowSlip(List<BorrowSlip> slips) {
        if (slips.isEmpty()) {
            displayNoItems("Bạn chưa có phiếu mượn nào.");
            return null;
        }
        String[][] rows = new String[slips.size()][4];
        for (int index = 0; index < slips.size(); index++) {
            BorrowSlip slip = slips.get(index);
            rows[index] = new String[] {
                String.valueOf(index + 1),
                slip.getSlipId(),
                ValidationUtil.displayString(slip.getBookTitle()),
                displaySlipStatus(slip.getSlipStatus())
            };
        }
        System.out.println("\n=== CHỌN PHIẾU MƯỢN ===");
        displayTable(
                new String[] {"#", "Mã phiếu", "Tựa sách", "Trạng thái"},
                rows);
        int selectedIndex =
                readSelection(slips.size(), "Chọn phiếu cần xem chi tiết (0 để quay lại): ");
        return selectedIndex < 0 ? null : slips.get(selectedIndex);
    }

    public void displayBorrowSuccess(String bookTitle, LocalDate borrowDate) {
        System.out.printf(
                "Yêu cầu mượn đã được tạo thành công cho tựa sách \"%s\" vào ngày %s; "
                        + "đang chờ thủ thư duyệt.%n",
                bookTitle, DateUtil.format(borrowDate));
    }

    public void displayBorrowFailure(String message) {
        System.out.println("Không thể gửi yêu cầu mượn: " + message);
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

    private static String displaySlipStatus(String status) {
        switch (status) {
            case "approved":
                return "Đã chấp nhận";
            case "reject":
                return "Từ chối";
            case "borrowed":
                return "Đã lấy sách";
            case "returned":
                return "Đã trả sách";
            case "overdue":
                return "Quá hạn";
            case "never_returned":
                return "Chưa trả sau 7 ngày";
            case "pending":
                return "Đang chờ duyệt";
            default:
                return status;
        }
    }

    private static LocalDateTime returnDate(BorrowSlip slip) {
        if ("reject".equals(slip.getSlipStatus())) {
            return null;
        }
        return slip.getReturnedAt() == null ? slip.getDueAt() : slip.getReturnedAt();
    }

    private static String formatDate(LocalDateTime dateTime) {
        return dateTime == null ? "Chưa cập nhật" : DateUtil.format(dateTime.toLocalDate());
    }

    private static long daysOverdue(BorrowSlip slip) {
        if (slip.getDueAt() == null) {
            return 0;
        }
        return Math.max(
                0,
                ChronoUnit.DAYS.between(slip.getDueAt().toLocalDate(), DateUtil.today()));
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
