package Views;

import Models.Book;
import Utilities.ValidationUtil;

import java.util.Objects;
import java.util.Scanner;

public class BookUpdateView {
    private final Scanner input;

    public BookUpdateView() {
        this(new Scanner(System.in));
    }

    public BookUpdateView(Scanner input) {
        this.input = Objects.requireNonNull(input, "Input không được null");
    }

    public Book readUpdatedBook(Book currentBook, boolean hasActiveBorrow) {
        Objects.requireNonNull(currentBook, "Tựa sách không được null");
        System.out.println("\n=== SỬA TỰA SÁCH ===");
        int selection = readFieldSelection(hasActiveBorrow);
        if (selection == 0) {
            return null;
        }

        Book updatedBook = new Book(
                currentBook.getBookId(),
                currentBook.getTitle(),
                currentBook.getCategoryId(),
                currentBook.getSecondaryCategoryId(),
                currentBook.getPublisherId(),
                currentBook.getPublicationYear(),
                currentBook.getMinReaderAge(),
                currentBook.getStatus(),
                currentBook.getDescription(),
                currentBook.getCreatedAt(),
                currentBook.getUpdatedAt());
        updatedBook.setTotalCopies(currentBook.getTotalCopies());

        if (selection == 10) {
            if (!hasActiveBorrow) {
                readTitle(updatedBook);
                readPublicationYear(updatedBook);
                readMinimumAge(updatedBook);
                readStatus(updatedBook);
            }
            readCategories(updatedBook);
            readPublisher(updatedBook);
            readDescription(updatedBook);
            readTotalCopies(updatedBook);
        } else {
            switch (selection) {
                case 1:
                    readTitle(updatedBook);
                    break;
                case 2:
                    readPrimaryCategory(updatedBook);
                    break;
                case 3:
                    readSecondaryCategory(updatedBook);
                    break;
                case 4:
                    readPublisher(updatedBook);
                    break;
                case 5:
                    readPublicationYear(updatedBook);
                    break;
                case 6:
                    readMinimumAge(updatedBook);
                    break;
                case 7:
                    readStatus(updatedBook);
                    break;
                case 8:
                    readDescription(updatedBook);
                    break;
                case 9:
                    readTotalCopies(updatedBook);
                    break;
                default:
                    throw new IllegalStateException("Lựa chọn trường cần sửa không hợp lệ");
            }
        }
        return updatedBook;
    }

    private int readFieldSelection(boolean hasActiveBorrow) {
        while (true) {
            System.out.println("Chọn trường cần sửa:");
            if (!hasActiveBorrow) {
                System.out.println("1. Tiêu đề");
            }
            System.out.println("2. Thể loại chính");
            System.out.println("3. Thể loại phụ");
            System.out.println("4. Nhà xuất bản");
            if (!hasActiveBorrow) {
                System.out.println("5. Năm xuất bản");
                System.out.println("6. Giới hạn độ tuổi");
                System.out.println("7. Trạng thái");
            }
            System.out.println("8. Mô tả");
            System.out.println("9. Tổng số bản sao");
            System.out.println("10. Sửa tất cả trường được phép");
            System.out.println("0. Quay lại");
            System.out.print("Lựa chọn: ");
            String value = input.nextLine().trim();
            try {
                int selection = ValidationUtil.parseInteger(value, "selection");
                ValidationUtil.integerRange(selection, 0, 10, "selection");
                if (selection == 0 || selection == 10
                        || selection == 2 || selection == 3 || selection == 4
                        || selection == 8 || selection == 9
                        || (!hasActiveBorrow
                        && (selection == 1 || selection == 5 || selection == 6 || selection == 7))) {
                    return selection;
                }
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
                continue;
            }
            System.out.println("Lựa chọn không hợp lệ. Vui lòng chọn lại.");
        }
    }

    private void readTitle(Book book) {
        book.setTitle(readUpdatedText("Tiêu đề", book.getTitle(), false, "title", 255));
    }

    private void readCategories(Book book) {
        readPrimaryCategory(book);
        readSecondaryCategory(book);
    }

    private void readPrimaryCategory(Book book) {
        book.setCategoryId(readUpdatedText(
                "Mã thể loại chính", book.getCategoryId(), true, "categoryId", 10));
    }

    private void readSecondaryCategory(Book book) {
        book.setSecondaryCategoryId(readUpdatedText(
                "Mã thể loại phụ", book.getSecondaryCategoryId(),
                true, "secondaryCategoryId", 10));
    }

    private void readPublisher(Book book) {
        book.setPublisherId(readUpdatedText(
                "Mã nhà xuất bản", book.getPublisherId(), true, "publisherId", 50));
    }

    private void readPublicationYear(Book book) {
        book.setPublicationYear(readInteger(
                "Năm xuất bản", book.getPublicationYear(), true, "publicationYear", 0, 3000));
    }

    private void readMinimumAge(Book book) {
        book.setMinReaderAge(readInteger(
                "Giới hạn độ tuổi", book.getMinReaderAge(), false, "minReaderAge", 0, 100));
    }

    private void readStatus(Book book) {
        book.setStatus(readStatus("Trạng thái active/inactive", book.getStatus()));
    }

    private void readDescription(Book book) {
        book.setDescription(readUpdatedText(
                "Mô tả", book.getDescription(), true, "description", Integer.MAX_VALUE));
    }

    private void readTotalCopies(Book book) {
        book.setTotalCopies(readInteger(
                "Tổng số bản sao", book.getTotalCopies(), false, "totalCopies", 0, 999));
    }

    public void displaySuccess(String message) {
        System.out.println(message);
    }

    public void displayFailure(String message, RuntimeException exception) {
        System.out.println(message + ": " + exception.getMessage());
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
