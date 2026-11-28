package Services;

import Repositories.BookRepository;

import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

import Models.Book;

public class BookService {
    private static final String ACTIVE = "active";
    private static final String INACTIVE = "inactive";

    private final BookRepository repository;
    private final BookCopyService bookCopyService;

    public BookService() {
        this(new BookRepository(), new BookCopyService());
    }

    public BookService(BookRepository repository) {
        this(repository, new BookCopyService());
    }

    public BookService(BookRepository repository, BookCopyService bookCopyService) {
        this.repository = Objects.requireNonNull(repository, "repository không được null");
        this.bookCopyService =
                Objects.requireNonNull(bookCopyService, "bookCopyService không được null");
    }

    public Optional<Book> findById(String bookId) {
        ServiceValidator.requireText(bookId, "bookId", 20);
        try {
            System.out.println("Tìm thấy sách với ID: " + bookId);
            return repository.findById(bookId);
        } catch (SQLException exception) {
            System.err.println("Lỗi khi tìm sách với ID: " + bookId);
            return Optional.empty();
        }
    }

    public void create(Book book) {
        Objects.requireNonNull(book, "book không được null");
        ServiceValidator.requireText(book.getTitle(), "title", 255);

        try {
            Optional<Book> matchingBook = repository.findByTitle(book.getTitle());
            if (matchingBook.isPresent()) {
                bookCopyService.addCopyForBook(matchingBook.get().getBookId());
                return;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể kiểm tra tựa sách có tên: " + book.getTitle(), exception);
        }

        createTitle(book);
    }

    public void createTitle(Book book) {
        Objects.requireNonNull(book, "book không được null");
        validateBook(book);
        if (book.getStatus() == null) {
            book.setStatus(ACTIVE);
        }
        validateBookStatus(book.getStatus());
        try {
            repository.insert(book);
            System.out.println("Sách đã được tạo thành công với ID: " + book.getBookId());
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể tạo tựa sách với ID: " + book.getBookId(), exception);
        }
    }

    public void update(Book book) {
        Objects.requireNonNull(book, "book không được null");
        try {
            if (!repository.findById(book.getBookId()).isPresent()) {
                System.out.println("Không tìm thấy sách với ID: " + book.getBookId());
                return;
            }
        } catch (SQLException exception) {
            System.err.println("Lỗi khi cập nhật sách với ID: " + book.getBookId());
        }
        validateBook(book);
        validateBookStatus(book.getStatus());

        try {
            repository.update(book);
            System.out.println("Cập nhật sách thành công với ID: " + book.getBookId());
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể cập nhật tựa sách với ID: " + book.getBookId(), exception);
        }
    }

    public void deleteById(String bookId) {
        ServiceValidator.requireText(bookId, "bookId", 20);
        try {
            if (!repository.findById(bookId).isPresent()) {
                System.out.println("Không tìm thấy sách với ID: " + bookId);
                return;
            }
            repository.deleteById(bookId);
            System.out.println("Xóa sách thành công với ID: " + bookId);
        } catch (SQLException exception) {
            System.err.println("Lỗi khi xóa sách với ID: " + bookId);
        }
    }

    private static void validateBook(Book book) {
        ServiceValidator.requireText(book.getBookId(), "bookId", 20);
        ServiceValidator.requireText(book.getTitle(), "title", 255);
        ServiceValidator.optionalText(book.getCategoryId(), "categoryId", 10);
        ServiceValidator.optionalText(
                book.getSecondaryCategoryId(), "secondaryCategoryId", 10);
        if (book.getSecondaryCategoryId() != null
                && (book.getCategoryId() == null
                || book.getSecondaryCategoryId().equals(book.getCategoryId()))) {
            throw new IllegalArgumentException(
                    "secondaryCategoryId phải khác categoryId và cần có categoryId");
        }
        ServiceValidator.optionalText(book.getPublisherId(), "publisherId", 50);
        ServiceValidator.integerRange(book.getPublicationYear(), 0, 3000, "publicationYear");
        ServiceValidator.integerRange(book.getMinReaderAge(), 0, 100, "minReaderAge");
    }

    private static void validateBookStatus(String status) {
        ServiceValidator.oneOf(status, "status", ACTIVE, INACTIVE);
    }
}