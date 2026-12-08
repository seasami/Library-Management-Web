package Controllers;

import Models.Book;
import Services.AuthService;
import Services.BookService;
import Services.BorrowingService;
import Views.BookCrudView;
import Views.BookDetailView;
import Views.BookView;
import Views.BorrowView;

import java.util.Objects;
import java.util.Optional;
import java.util.Scanner;

public class BookController {
    private final AuthService authService;
    private final BookService bookService;
    private final BookView bookView;
    private final BookCrudView bookCrudView;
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
        this.bookCrudView = new BookCrudView(this.input);
        this.bookDetailView = new BookDetailView(this.authService, bookService);
        this.borrowController = new BorrowController(
                this.authService,
                new BorrowingService(this.authService),
                new BorrowView(this.input));
    }

    public void run() {
        boolean running = true;
        while (running) {
            System.out.println("\n=== TRA CỨU TỰA SÁCH ===");
            System.out.println("1. Xem danh sách tựa sách");
            System.out.println("2. Xem chi tiết tựa sách theo mã");
            System.out.println("3. Quản lý mượn/gia hạn");
            System.out.println("0. Quay lại");
            System.out.print("Chọn chức năng: ");

            switch (input.nextLine().trim()) {
                case "1":
                    displayBookListMenu();
                    break;
                case "2":
                    System.out.print("Nhập mã tựa sách: ");
                    while (true) {
                        String bookId = input.nextLine().trim();
                        if (bookId.isEmpty()) {
                            System.out.print("Mã tựa sách không được để trống. Vui lòng nhập lại: ");
                        } 
                        else {
                            openBookDetailsById(bookId);
                            break;
                        }
                    }
                    break;
                case "3":
                    borrowController.run();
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
        bookView.displayBookAll();
    }

    private void displayBookListMenu() {
        while (true) {
            displayBookList();
            if (!isCurrentRole("Librarian")) {
                return;
            }

            switch (bookCrudView.readListAction()) {
                case "1":
                    createBook();
                    break;
                case "2":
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
            if (bookCrudView.confirmEdit()) {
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
        Book book = bookCrudView.readNewBook();
        try {
            bookService.createTitle(book);
            bookCrudView.displaySuccess("Đã thêm tựa sách.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            bookCrudView.displayFailure("Không thể thêm tựa sách", exception);
        }
    }

    private void deleteBook() {
        authService.requireLibrarian();
        String bookId = bookCrudView.readBookIdForDelete();
        try {
            bookService.deleteById(bookId);
            bookCrudView.displaySuccess("Đã xóa tựa sách: " + bookId);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            bookCrudView.displayFailure("Không thể xóa tựa sách", exception);
        }
    }

    private void updateBook(Book currentBook) {
        authService.requireLibrarian();
        Book updatedBook = bookCrudView.readUpdatedBook(currentBook);
        try {
            bookService.update(updatedBook);
            bookCrudView.displaySuccess("Đã cập nhật tựa sách: " + updatedBook.getBookId());
        } catch (IllegalArgumentException | IllegalStateException exception) {
            bookCrudView.displayFailure("Không thể sửa tựa sách", exception);
        }
    }

    private boolean isCurrentRole(String role) {
        return authService.getCurrentRoleName()
                .map(role::equalsIgnoreCase)
                .orElse(false);
    }

    public static void main(String[] args) {
        BookController bookController = new BookController();
        AccountController accountController = new AccountController(bookController.authService, bookController.input);
        accountController.run();
        bookController.run();
    }
}