package Services;

import Repositories.BookRepository;
import Utilities.DateUtil;
import Utilities.ValidationUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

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

    public List<Book> findBorrowableBooks(LocalDate readerDob) {
        int readerAge = readerDob == null
                ? -1
                : DateUtil.calculateAge(readerDob, DateUtil.today());
        return findAll().stream()
                .filter(book -> ACTIVE.equals(book.getStatus()))
                .filter(book -> book.getAvailableCopies() > 0)
                .filter(book -> book.getMinReaderAge() == null
                        || book.getMinReaderAge() == 0
                        || (readerAge >= 0 && readerAge >= book.getMinReaderAge()))
                .collect(Collectors.toList());
    }

    public List<Book> findByStatus(String status) {
        ValidationUtil.oneOf(status, "status", ACTIVE, INACTIVE);
        return findAll().stream()
                .filter(book -> status.equals(book.getStatus()))
                .collect(Collectors.toList());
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
        createTitle(book, 1);
    }

    public void createTitle(Book book, int totalCopies) {
        Objects.requireNonNull(book, "book không được null");
        if (book.getBookId() == null || book.getBookId().isBlank()) {
            try {
                book.setBookId(String.format(
                        java.util.Locale.ROOT, "B%03d", repository.getNextBookIdSequence()));
            } catch (SQLException exception) {
                throw new IllegalStateException("Không thể tạo mã tựa sách tự động", exception);
            }
        }
        validateBook(book);
        ValidationUtil.integerRange(totalCopies, 1, 999, "totalCopies");
        if (book.getStatus() == null) {
            book.setStatus(ACTIVE);
        }
        validateBookStatus(book.getStatus());
        try {
            if (repository.exists(book.getBookId())) {
                throw new IllegalArgumentException(
                        "Mã tựa sách đã tồn tại: " + book.getBookId());
            }
            bookCopyService.validateTotalCopies(book.getBookId(), totalCopies);
            repository.insert(book);
            try {
                bookCopyService.addCopyForBook(book.getBookId());
                if (totalCopies > 1) {
                    bookCopyService.setTotalCopies(book.getBookId(), totalCopies);
                }
                book.setAvailableCopies(totalCopies);
                book.setTotalCopies(totalCopies);
            } catch (RuntimeException exception) {
                try {
                    repository.deleteById(book.getBookId());
                } catch (SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }
                throw exception;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể tạo tựa sách với ID: " + book.getBookId(), exception);
        }
    }

    public void update(Book book) {
        Objects.requireNonNull(book, "book không được null");
        validateBook(book);
        validateBookStatus(book.getStatus());
        ValidationUtil.integerRange(book.getTotalCopies(), 0, 999, "totalCopies");

        try {
            Book currentBook = repository.findById(book.getBookId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Không tìm thấy sách với ID: " + book.getBookId()));
            ensureChangesAllowed(currentBook, book);
            if (book.getTotalCopies() < currentBook.getBorrowedCopies()) {
                throw new IllegalArgumentException(
                        "Tổng số bản sao không được ít hơn số bản sao đang được mượn: "
                                + currentBook.getBorrowedCopies());
            }
            boolean copyCountChanged =
                    book.getTotalCopies() != currentBook.getTotalCopies();
            if (copyCountChanged) {
                bookCopyService.validateTotalCopies(
                        book.getBookId(), book.getTotalCopies());
            }
            int affected = repository.update(book);
            if (affected == 0 && !repository.exists(book.getBookId())) {
                throw new IllegalStateException("Tựa sách không còn tồn tại để cập nhật");
            }
            if (copyCountChanged) {
                bookCopyService.setTotalCopies(book.getBookId(), book.getTotalCopies());
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể cập nhật tựa sách với ID: " + book.getBookId(), exception);
        }
    }

    private static void ensureChangesAllowed(Book currentBook, Book updatedBook) {
        if (currentBook.getBorrowedCopies() == 0) {
            return;
        }
        if (!Objects.equals(currentBook.getTitle(), updatedBook.getTitle())
                || !Objects.equals(
                        currentBook.getPublicationYear(), updatedBook.getPublicationYear())
                || !Objects.equals(currentBook.getMinReaderAge(), updatedBook.getMinReaderAge())
                || !Objects.equals(currentBook.getStatus(), updatedBook.getStatus())) {
            throw new IllegalArgumentException(
                    "Khi tựa sách đang có bản sao được mượn, chỉ được sửa mô tả, thể loại, "
                            + "nhà xuất bản và số lượng bản sao");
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