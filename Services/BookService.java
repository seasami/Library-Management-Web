package Services;

import Repositories.BookRepository;
import Utilities.ValidationUtil;

import java.sql.SQLException;
import java.util.List;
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
        this.repository = Objects.requireNonNull(repository, "Object Book Repository không được null");
        this.bookCopyService =
                Objects.requireNonNull(bookCopyService, "Object BookCopy Service không được null");
    }

    public List<Book> findAll() {
        try {
            return repository.all();
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải danh sách tựa sách", exception);
        }
    }

    public Optional<Book> findById(String bookId) {
        ValidationUtil.requireText(bookId, "bookId", 20);
        try {
            return repository.findById(bookId);
        } catch (SQLException exception) {
            System.err.println("Lỗi khi tìm sách với ID: " + bookId);
            return Optional.empty();
        }
    }

    public Optional<Book> findByTitle(String title) {
        ValidationUtil.requireText(title, "title", 255);
        try {
            System.out.println("Tìm thấy sách với tên: " + title);
            return repository.findByTitle(title);
        } catch (SQLException exception) {
            System.err.println("Lỗi khi tìm sách với tên: " + title);
            return Optional.empty();
        }
    }

    public void create(Book book) {
        Objects.requireNonNull(book, "book không được null");
        ValidationUtil.requireText(book.getTitle(), "title", 255);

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
        validateBook(book);
        validateBookStatus(book.getStatus());

        try {
            if (!repository.exists(book.getBookId())) {
                throw new IllegalArgumentException("Không tìm thấy sách với ID: " + book.getBookId());
            }
            int affected = repository.update(book);
            if (affected == 0) {
                throw new IllegalStateException("Không có dữ liệu sách nào được cập nhật");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể cập nhật tựa sách với ID: " + book.getBookId(), exception);
        }
    }

    public void deleteById(String bookId) {
        ValidationUtil.requireText(bookId, "bookId", 20);
        try {
            if (!repository.exists(bookId)) {
                throw new IllegalArgumentException("Không tìm thấy sách với ID: " + bookId);
            }
            int affected = repository.deleteById(bookId);
            if (affected == 0) {
                throw new IllegalStateException("Không có dữ liệu sách nào được xóa");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể xóa sách với ID: " + bookId, exception);
        }
    }

    private static void validateBook(Book book) {
        ValidationUtil.requireText(book.getBookId(), "bookId", 20);
        ValidationUtil.requireText(book.getTitle(), "title", 255);
        ValidationUtil.optionalText(book.getCategoryId(), "categoryId", 10);
        ValidationUtil.optionalText(
                book.getSecondaryCategoryId(), "secondaryCategoryId", 10);
        if (book.getSecondaryCategoryId() != null
                && (book.getCategoryId() == null
                || book.getSecondaryCategoryId().equals(book.getCategoryId()))) {
            throw new IllegalArgumentException(
                    "secondaryCategoryId phải khác categoryId và cần có categoryId");
        }
        ValidationUtil.optionalText(book.getPublisherId(), "publisherId", 50);
        ValidationUtil.integerRange(book.getPublicationYear(), 0, 3000, "publicationYear");
        ValidationUtil.integerRange(book.getMinReaderAge(), 0, 100, "minReaderAge");
    }

    private static void validateBookStatus(String status) {
        ValidationUtil.oneOf(status, "status", ACTIVE, INACTIVE);
    }
}