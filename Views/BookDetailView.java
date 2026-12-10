package Views;

import Models.Book;
import Services.AuthService;
import Services.BookService;
import Utilities.ValidationUtil;

import java.util.Optional;

public class BookDetailView {
    private final AuthService authService;
    private final BookService bookService;

    public BookDetailView() {
        this(new AuthService(), new BookService());
    }

    public BookDetailView(BookService bookService) {
        this(new AuthService(), bookService);
    }

    public BookDetailView(AuthService authService, BookService bookService) {
        this.authService = authService;
        this.bookService = bookService;
    }

    public void displayById(String bookId) {
        authService.requireLoggedIn();
        try {
            Optional<Book> book = bookService.findById(bookId);
            if (book.isEmpty()) {
                System.out.println("Không tìm thấy sách với mã: " + bookId);
                return;
            }
            displayBook(book.get());
        } catch (IllegalArgumentException exception) {
            System.out.println("Không thể hiển thị chi tiết tựa sách. " + exception.getMessage());
        } catch (IllegalStateException exception) {
            System.out.println("Không thể tải chi tiết tựa sách. " + exception.getMessage());
        }
    }

    public void displayBook(Book book) {
        // authService.requireLoggedIn();

        if (book == null) {
            System.out.println("Tựa sách không tồn tại.");
            return;
        }

        String publicationYear = book.getPublicationYear() == null
                ? "Chưa cập nhật"
                : String.valueOf(book.getPublicationYear());

        System.out.println("\n=== CHI TIẾT SÁCH ===");
        printField("Mã sách", ValidationUtil.displayString(book.getBookId()));
        printField("Tiêu đề", ValidationUtil.displayString(book.getTitle()));
        printField("Tác giả", ValidationUtil.displayString(book.getAuthorNames()));
        printField("Thể loại chính", ValidationUtil.displayCategory(book.getCategoryName()));
        printField("Thể loại phụ", ValidationUtil.displayCategory(book.getSecondaryCategoryName()));
        printField("Nhà xuất bản", ValidationUtil.displayString(book.getPublisherName()));
        printField("Năm xuất bản", publicationYear);
        printField("Giới hạn độ tuổi", ValidationUtil.isAgeRestrict(book.getMinReaderAge()));
        printField("Trạng thái", ValidationUtil.displayString(book.getStatus()));
        printField("Số bản sao có sẵn", ValidationUtil.displayInt(book.getAvailableCopies()));
        printField("Tổng số bản sao", ValidationUtil.displayInt(book.getTotalCopies()));
        if (!authService.getCurrentRoleName()
                .filter("Reader"::equalsIgnoreCase)
                .isPresent()) {
            printField("Số người mượn", ValidationUtil.displayInt(book.getBorrowerCount()));
        }
        printField("Mô tả", ValidationUtil.displayString(book.getDescription()));
    }

    private static void printField(String label, String value) {
        System.out.printf("%-22s: %s%n", label, value);
    }
}
