package Views;

import Models.Book;
import Utilities.ValidationUtil;

import java.util.Objects;
import java.util.Scanner;

public class BookCreateView {
    private final Scanner input;

    public BookCreateView() {
        this(new Scanner(System.in));
    }

    public BookCreateView(Scanner input) {
        this.input = Objects.requireNonNull(input, "Input không được null");
    }

    public Book readNewBook() {
        System.out.println("\n=== THÊM TỰA SÁCH ===");
        Book book = new Book();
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
        book.setTotalCopies(readInteger(
                "Số lượng bản sao (mặc định 1): ", 1, false,
                "totalCopies", 1, 999));
        return book;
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
