package Views;

import Models.Book;
import Utilities.ValidationUtil;

import java.util.Objects;
import java.util.Scanner;

public class BookCrudView {
    private final Scanner input;

    public BookCrudView() {
        this(new Scanner(System.in));
    }

    public BookCrudView(Scanner input) {
        this.input = Objects.requireNonNull(input, "Input không được null");
    }

    public String readListAction() {
        while (true) {
            System.out.println("\n1. Thêm tựa sách");
            System.out.println("2. Xóa tựa sách theo mã");
            System.out.println("0. Quay lại");
            System.out.print("Chọn chức năng: ");
            String action = input.nextLine().trim();
            if ("0".equals(action) || "1".equals(action) || "2".equals(action)) {
                return action;
            }
            System.out.println("Lựa chọn không hợp lệ. Vui lòng chọn lại.");
        }
    }

    public boolean confirmEdit() {
        while (true) {
            System.out.println("\n1. Sửa tựa sách này");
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

    public Book readNewBook() {
        System.out.println("\n=== THÊM TỰA SÁCH ===");
        Book book = new Book();
        book.setBookId(readRequiredText("Mã tựa sách: ", "bookId", 20));
        book.setTitle(readRequiredText("Tiêu đề: ", "title", 255));
        book.setCategoryId(readOptionalText(
                "Mã thể loại chính (có thể để trống): ", "categoryId", 10));
        book.setSecondaryCategoryId(readOptionalText(
                "Mã thể loại phụ (có thể để trống): ", "secondaryCategoryId", 10));
        book.setPublisherId(readOptionalText(
                "Mã nhà xuất bản (có thể để trống): ", "publisherId", 50));
        book.setPublicationYear(readInteger(
                "Năm xuất bản (có thể để trống): ", null, true,
                "publicationYear", 0, 3000));
        book.setMinReaderAge(readInteger(
                "Giới hạn độ tuổi (mặc định 0): ", 0, false,
                "minReaderAge", 0, 100));
        book.setStatus(readStatus("Trạng thái active/inactive (mặc định active): ", null));
        book.setDescription(readOptionalText(
                "Mô tả (có thể để trống): ", "description", Integer.MAX_VALUE));
        return book;
    }

    public String readBookIdForDelete() {
        return readRequiredText("Nhập mã tựa sách cần xóa: ", "bookId", 20);
    }

    public Book readUpdatedBook(Book currentBook) {
        Objects.requireNonNull(currentBook, "Tựa sách không được null");
        System.out.println("\n=== SỬA TỰA SÁCH ===");
        return new Book(
                currentBook.getBookId(),
                readUpdatedText("Tiêu đề", currentBook.getTitle(), false, "title", 255),
                readUpdatedText(
                        "Mã thể loại chính", currentBook.getCategoryId(), true, "categoryId", 10),
                readUpdatedText("Mã thể loại phụ", currentBook.getSecondaryCategoryId(),
                        true, "secondaryCategoryId", 10),
                readUpdatedText(
                        "Mã nhà xuất bản", currentBook.getPublisherId(), true, "publisherId", 50),
                readInteger("Năm xuất bản", currentBook.getPublicationYear(), true,
                        "publicationYear", 0, 3000),
                readInteger("Giới hạn độ tuổi", currentBook.getMinReaderAge(), true,
                        "minReaderAge", 0, 100),
                readStatus("Trạng thái active/inactive", currentBook.getStatus()),
                readUpdatedText("Mô tả", currentBook.getDescription(), true,
                        "description", Integer.MAX_VALUE),
                currentBook.getCreatedAt(),
                currentBook.getUpdatedAt());
    }

    public void displaySuccess(String message) {
        System.out.println(message);
    }

    public void displayFailure(String message, RuntimeException exception) {
        System.out.println(message + ": " + exception.getMessage());
    }

    private String readRequiredText(String prompt, String field, int maxLength) {
        while (true) {
            System.out.print(prompt);
            String value = input.nextLine().trim();
            try {
                ValidationUtil.requireText(value, field, maxLength);
                return value;
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
            }
        }
    }

    private String readOptionalText(String prompt, String field, int maxLength) {
        while (true) {
            System.out.print(prompt);
            String value = input.nextLine().trim();
            String normalizedValue = value.isEmpty() ? null : value;
            try {
                ValidationUtil.optionalText(normalizedValue, field, maxLength);
                return normalizedValue;
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
            }
        }
    }

    private String readUpdatedText(
            String label, String currentValue, boolean clearable, String field, int maxLength) {
        String current = currentValue == null ? "" : currentValue;
        while (true) {
            System.out.printf(
                    "%s [%s] (Enter giữ nguyên%s): ",
                    label,
                    current,
                    clearable ? ", - để xóa" : "");
            String value = input.nextLine().trim();
            if (value.isEmpty()) {
                return currentValue;
            }
            if (clearable && "-".equals(value)) {
                return null;
            }
            try {
                if (clearable) {
                    ValidationUtil.optionalText(value, field, maxLength);
                } else {
                    ValidationUtil.requireText(value, field, maxLength);
                }
                return value;
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
            }
        }
    }

    private String readStatus(String prompt, String currentValue) {
        while (true) {
            String current = currentValue == null ? "" : currentValue;
            System.out.printf("%s [%s]: ", prompt, current);
            String value = input.nextLine().trim();
            if (value.isEmpty()) {
                return currentValue;
            }
            try {
                ValidationUtil.oneOf(value, "status", "active", "inactive");
                return value;
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
            }
        }
    }

    private Integer readInteger(
            String prompt,
            Integer currentValue,
            boolean clearable,
            String field,
            int minimum,
            int maximum) {
        while (true) {
            String current = currentValue == null ? "" : currentValue.toString();
            System.out.printf(
                    "%s [%s]%s: ",
                    prompt,
                    current,
                    clearable ? " (Enter giữ nguyên, - để xóa)" : "");
            String value = input.nextLine().trim();
            if (value.isEmpty()) {
                return currentValue;
            }
            if (clearable && "-".equals(value)) {
                return null;
            }
            try {
                Integer parsedValue = ValidationUtil.parseInteger(value, field);
                ValidationUtil.integerRange(parsedValue, minimum, maximum, field);
                return parsedValue;
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
            }
        }
    }
}
