package Views;

import Models.Book;
import Services.AuthService;
import Services.BookService;
import Utilities.ValidationUtil;

import java.util.List;

public class BookView {
    private static final String[] BOOK_TABLE_HEADERS = {
        "Mã sách", "Tiêu đề", "Tác giả", "Thể loại chính",
        "Thể loại phụ", "Trạng thái", "Bản sao có sẵn"
    };
    private final BookService bookService;

    public BookView(AuthService authService, BookService bookService, String bookTitle,
            String bookAuthor, String bookCategory, String bookSecondaryCategory,
            String status, int availableCopies) {
        this.bookService = bookService;
    }

    public void displayBookAll() {
        // authService.requireLoggedIn();

        try {
            List<Book> books = bookService.findAll();
            if (books.isEmpty()) {
                System.out.println("Thư viện sách hiện đang trống.");
                return;
            }

            System.out.println("\n=== DANH SÁCH CÁC TỰA SÁCH ===");
            String[][] rows = new String[books.size()][BOOK_TABLE_HEADERS.length];
            int rowIndex = 0;
            for (Book book : books) {
                rows[rowIndex++] = new String[] {
                    ValidationUtil.displayString(book.getBookId()),
                    ValidationUtil.displayString(book.getTitle()),
                    ValidationUtil.displayString(book.getAuthorNames()),
                    ValidationUtil.displayCategory(book.getCategoryName()),
                    ValidationUtil.displayCategory(book.getSecondaryCategoryName()),
                    ValidationUtil.displayString(book.getStatus()),
                    ValidationUtil.displayInt(book.getAvailableCopies())
                };
            }
            displayBookTable(rows);
        } catch (IllegalStateException exception) {
            System.out.println("Không thể tải thư viện sách. " + exception.getMessage());
        }
    }

    private static void displayBookTable(String[][] rows) {
        int[] widths = new int[BOOK_TABLE_HEADERS.length];
        for (int column = 0; column < widths.length; column++) {
            widths[column] = BOOK_TABLE_HEADERS[column].length();
            for (String[] row : rows) {
                widths[column] = Math.max(widths[column], row[column].length());
            }
        }

        printTableBorder(widths);
        printTableRow(BOOK_TABLE_HEADERS, widths);
        printTableBorder(widths);
        for (String[] row : rows) {
            printTableRow(row, widths);
        }
        printTableBorder(widths);
    }

    private static void printTableRow(String[] cells, int[] widths) {
        System.out.print("|");
        for (int column = 0; column < widths.length; column++) {
            System.out.printf(" %-"+ widths[column] + "s |", cells[column]);
        }
        System.out.println();
    }

    private static void printTableBorder(int[] widths) {
        for (int width : widths) {
            System.out.print("+" + "-".repeat(width + 2));
        }
        System.out.println("+");
    }

    public static void main(String[] args) {
        AuthService authService = new AuthService();
        BookService bookService = new BookService();
        BookView bookView = new BookView(authService, bookService, null, null, null, null, null, 0);
        bookView.displayBookAll();
    }
}