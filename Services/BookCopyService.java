package Services;

import Repositories.BookCopyRepository;

import java.sql.SQLException;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import Models.BookCopy;

public class BookCopyService {
    private static final String AVAILABLE = "available";
    private static final String MAINTENANCE = "maintenance";
    private static final String RETIRED = "retired";

    private final BookCopyRepository repository;

    public BookCopyService() {
        this(new BookCopyRepository());
    }

    public BookCopyService(BookCopyRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository không được null");
    }

    public Optional<BookCopy> findById(String copyId) {
        ServiceValidator.requireText(copyId, "copyId", 5);
        try {
            return repository.findById(copyId);
        } catch (Exception ex) {
            System.out.println("Lỗi khi tìm bản sao sách " + copyId + ": " + ex.getMessage());
            return Optional.empty();
        }
    }

    public void create(BookCopy bookCopy) {
        addCopy(bookCopy);
    }

    public void addCopyForBook(String bookId) {
        ServiceValidator.requireText(bookId, "bookId", 20);
        try {
            String copyId = String.format(
                    Locale.ROOT, "CP%03d", repository.getNextCopyIdSequence());
            String copyCode = "LIB-" + bookId + "-"
                    + String.format(
                            Locale.ROOT, "%03d",
                            repository.getNextCopyCodeSequence(bookId));

            BookCopy bookCopy = new BookCopy();
            bookCopy.setCopyId(copyId);
            bookCopy.setBookId(bookId);
            bookCopy.setCopyCode(copyCode);
            addCopy(bookCopy);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể tạo mã cho bản sao của tựa sách: " + bookId, exception);
        }
    }

    public void addCopy(BookCopy bookCopy) {
        Objects.requireNonNull(bookCopy, "bookCopy không được null");
        ServiceValidator.requireText(bookCopy.getCopyId(), "copyId", 5);
        ServiceValidator.requireText(bookCopy.getBookId(), "bookId", 20);
        ServiceValidator.requireText(bookCopy.getCopyCode(), "copyCode", 50);

        if (bookCopy.getCopyStatus() == null) {
            bookCopy.setCopyStatus(AVAILABLE);
        }
        validateCopyStatus(bookCopy.getCopyStatus());
        try {
            repository.insert(bookCopy);
            System.out.println("Tạo bản sao sách thành công với Copy ID: " + bookCopy.getCopyId());
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể tạo bản sao sách với Copy ID: " + bookCopy.getCopyId(),
                    exception);
        }
    }

    public void update(BookCopy bookCopy) {
        Objects.requireNonNull(bookCopy, "bookCopy không được null");
        try {
            if (!repository.findById(bookCopy.getCopyId()).isPresent()) {
                System.out.println("Không tìm thấy bản sao sách với Copy ID: " + bookCopy.getCopyId());
                return;
            }
        } catch (Exception exception) {
            System.out.println("Lỗi khi tìm bản sao sách " + bookCopy.getCopyId() + ": " + exception.getMessage());
            return;
        }
        ServiceValidator.requireText(bookCopy.getBookId(), "bookId", 20);
        ServiceValidator.requireText(bookCopy.getCopyCode(), "copyCode", 50);
        validateCopyStatus(bookCopy.getCopyStatus());
        
        try {
            repository.update(bookCopy);
            System.out.println("Cập nhật bản sao sách thành công với Copy ID: " + bookCopy.getCopyId());
        } catch (SQLException exception) {
            System.out.println("Lỗi khi cập nhật bản sao sách " + bookCopy.getCopyId() + ": " + exception.getMessage());
        }
    }

    public void deleteById(String copyId) {
        ServiceValidator.requireText(copyId, "copyId", 5);
        try {
            if (!repository.findById(copyId).isPresent()) {
                System.out.println("Không tìm thấy bản sao sách với Copy ID: " + copyId);
                return;
            }
            repository.deleteById(copyId);
            System.out.println("Xóa bản sao sách thành công với Copy ID: " + copyId);
        } catch (SQLException exception) {
            System.out.println("Lỗi khi xóa bản sao sách " + copyId + ": " + exception.getMessage());
        }
    }

    private static void validateCopyStatus(String status) {
        ServiceValidator.oneOf(
                status, "copyStatus", AVAILABLE, MAINTENANCE, RETIRED);
    }
}