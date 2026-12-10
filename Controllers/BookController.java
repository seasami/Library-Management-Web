package Controllers;

import Models.Book;
import Services.AuthService;
import Services.BookService;
import Services.BorrowingService;
import Views.BookCreateView;
import Views.BookDetailView;
import Views.BookDeleteView;
import Views.BookUpdateView;
import Views.BookView;
import java.util.Objects;
import java.util.Optional;
import java.util.Scanner;

public class BookController {
    private final AuthService authService;
    private final BookService bookService;
    private final BookView bookView;
    private final BookCreateView bookCreateView;
    private final BookUpdateView bookUpdateView;
    private final BookDeleteView bookDeleteView;
    private final BookDetailView bookDetailView;
    private final BorrowController borrowController;
    private final Scanner input;

    public BookController() {
        this(new AuthService(), new BookService(), new Scanner(System.in));
    }

    public BookController(AuthService authService, BookService bookService, Scanner input) {
        this.authService = Objects.requireNonNull(authService, "AuthService không được null");
        this.bookService = Objects.requireNonNull(bookService, "BookService không được null");
        this.input = Objects.requireNonNull(input, "Input không được null");
        this.bookView = new BookView(
                this.authService, bookService, null, null, null, null, null, 0);
        this.bookCreateView = new BookCreateView(this.input);
        this.bookUpdateView = new BookUpdateView(this.input);
        this.bookDeleteView = new BookDeleteView(this.input);
        this.bookDetailView = new BookDetailView(this.authService, bookService);
        this.borrowController = new BorrowController(
                this.authService,
                new BorrowingService(this.authService),
                this.input);
    }

    public void run() {
        boolean running = true;
        while (running) {
            System.out.println("\n=== TRA CỨU TỰA SÁCH ===");
            System.out.println("1. Xem danh sách tựa sách");
            System.out.println("2. Xem chi tiết tựa sách theo mã");
            System.out.println("0. Quay lại");
            System.out.print("Chọn chức năng: ");

            switch (input.nextLine().trim()) {
                case "1":
                    displayBookListMenu();
                    break;
                case "2":
                    openBookDetailsById(readBookIdForDetails());
                    break;
                case "0":
                    running = false;
                    break;
                default:
                    System.out.println("Lựa chọn không hợp lệ. Vui lòng chọn lại.");
                    break;
            }
        }
    }

    public void displayBookList() {
        authService.requireLoggedIn();
        try {
            if (isCurrentRole("Reader")) {
                Models.Reader reader = authService.getCurrentReader()
                        .orElseThrow(() -> new IllegalStateException(
                                "Không tìm thấy hồ sơ độc giả hiện tại"));
                bookView.displayReaderBooks(
                        bookService.findBorrowableBooks(reader.getDob()),
                        reader.getDob() == null);
                return;
            }
            bookView.displayBooks(bookService.findAll(), false);
        } catch (IllegalStateException exception) {
            System.out.println("Không thể tải danh sách tựa sách: " + exception.getMessage());
        }
    }

    private void displayBookListMenu() {
        if (!isCurrentRole("Librarian")) {
            displayBookList();
            return;
        }

        while (true) {
            System.out.println("\n=== QUẢN LÝ DANH SÁCH TỰA SÁCH ===");
            System.out.println("1. In tất cả sách");
            System.out.println("2. In sách active");
            System.out.println("3. In sách inactive");
            System.out.println("4. Xem chi tiết tựa sách theo mã");
            System.out.println("5. Thêm tựa sách");
            System.out.println("6. Xóa tựa sách theo mã");
            System.out.println("0. Quay lại");
            System.out.print("Chọn chức năng: ");

            switch (input.nextLine().trim()) {
                case "1":
                    displayBookListByStatus(null);
                    break;
                case "2":
                    displayBookListByStatus("active");
                    break;
                case "3":
                    displayBookListByStatus("inactive");
                    break;
                case "4":
                    openBookDetailsById(readBookIdForDetails());
                    break;
                case "5":
                    createBook();
                    break;
                case "6":
                    deleteBook();
                    break;
                case "0":
                    return;
                default:
                    System.out.println("Lựa chọn không hợp lệ. Vui lòng chọn lại.");
                    break;
            }
        }
    }

    private void displayBookListByStatus(String status) {
        try {
            bookView.displayBooks(
                    status == null ? bookService.findAll() : bookService.findByStatus(status),
                    false);
        } catch (IllegalStateException exception) {
            System.out.println("Không thể tải danh sách tựa sách: " + exception.getMessage());
        }
    }

    private String readBookIdForDetails() {
        while (true) {
            System.out.print("Nhập mã tựa sách: ");
            String bookId = input.nextLine().trim();
            if (!bookId.isEmpty()) {
                return bookId;
            }
            System.out.print("Mã tựa sách không được để trống. Vui lòng nhập lại: ");
        }
    }

    public void displayBookDetailsById(String bookId) {
        authService.requireLoggedIn();
        findAndDisplayBook(bookId);
    }

    private void openBookDetailsById(String bookId) {
        authService.requireLoggedIn();
        Optional<Book> book = findAndDisplayBook(bookId);
        if (book.isEmpty()) {
            return;
        }

        if (isCurrentRole("Librarian")) {
            if (confirmUpdate()) {
                updateBook(book.get());
            }
        } else if (isCurrentRole("Reader")) {
            borrowController.borrowBook(bookId);
        }
    }

    private Optional<Book> findAndDisplayBook(String bookId) {
        try {
            Optional<Book> book = bookService.findById(bookId);
            if (book.isEmpty()) {
                System.out.println("Book ID không tồn tại: " + bookId);
                return Optional.empty();
            }
            bookDetailView.displayBook(book.get());
            return book;
        } catch (IllegalArgumentException exception) {
            System.out.println("Book ID không hợp lệ: " + exception.getMessage());
        } catch (IllegalStateException exception) {
            System.out.println("Không thể tải chi tiết tựa sách: " + exception.getMessage());
        }
        return Optional.empty();
    }

    private void createBook() {
        authService.requireLibrarian();
        Book book = bookCreateView.readNewBook();
        try {
            bookService.createTitle(book, book.getTotalCopies());
            bookCreateView.displaySuccess(
                    "Đã thêm tựa sách với mã: " + book.getBookId()
                            + " và " + book.getTotalCopies() + " bản sao.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            bookCreateView.displayFailure("Không thể thêm tựa sách", exception);
        }
    }

    private void deleteBook() {
        authService.requireLibrarian();
        String bookId = bookDeleteView.readBookId();
        try {
            bookService.deleteById(bookId);
            bookDeleteView.displaySuccess("Đã xóa tựa sách: " + bookId);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            bookDeleteView.displayFailure("Không thể xóa tựa sách", exception);
        }
    }

    private void updateBook(Book currentBook) {
        authService.requireLibrarian();
        Book updatedBook =
                bookUpdateView.readUpdatedBook(currentBook, currentBook.getBorrowedCopies() > 0);
        if (updatedBook == null) {
            return;
        }
        try {
            bookService.update(updatedBook);
            bookUpdateView.displaySuccess("Đã cập nhật tựa sách: " + updatedBook.getBookId());
        } catch (IllegalArgumentException | IllegalStateException exception) {
            bookUpdateView.displayFailure("Không thể sửa tựa sách", exception);
        }
    }

    private boolean confirmUpdate() {
        while (true) {
            System.out.println("\n1. Sửa tựa sách này");
            System.out.println("0. Quay lại");
            System.out.print("Chọn chức năng: ");
            switch (input.nextLine().trim()) {
                case "1":
                    return true;
                case "0":
                    return false;
                default:
                    System.out.println("Lựa chọn không hợp lệ. Vui lòng chọn lại.");
                    break;
            }
        }
    }

    private boolean isCurrentRole(String role) {
        return authService.getCurrentRoleName()
                .map(role::equalsIgnoreCase)
                .orElse(false);
    }

    public static void main(String[] args) {
        new MenuController().run();
    }
}