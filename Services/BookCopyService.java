package Services;

import Repositories.BookCopyRepository;
import Utilities.ValidationUtil;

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
        this.repository = Objects.requireNonNull(repository, "Object BookCopy Repository không được null");
    }

    public Optional<BookCopy> findById(String copyId) {
        ValidationUtil.requireText(copyId, "copyId", 5);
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
        ValidationUtil.requireText(bookId, "bookId", 20);
        try {
            String copyId = String.format(
                    Locale.ROOT, "CP%03d", repository.getNextCopyIdSequence());
            String copyCode = "LIB-" + bookId + "-"
                    + String.format(
                            Locale.ROOT, "%03d",
                            repository.getNextCopyCodeSequence(bookId));

            BookCopy bookCopy = new BookCopy(copyId, bookId, copyCode, AVAILABLE, null);
            addCopy(bookCopy);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể tạo mã cho bản sao của tựa sách: " + bookId, exception);
        }
    }

    public void addCopy(BookCopy bookCopy) {
        Objects.requireNonNull(bookCopy, "bookCopy không được null");
        ValidationUtil.requireText(bookCopy.getCopyId(), "copyId", 5);
        ValidationUtil.requireText(bookCopy.getBookId(), "bookId", 20);
        ValidationUtil.requireText(bookCopy.getCopyCode(), "copyCode", 50);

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
        ValidationUtil.requireText(bookCopy.getCopyId(), "copyId", 5);
        ValidationUtil.requireText(bookCopy.getBookId(), "bookId", 20);
        ValidationUtil.requireText(bookCopy.getCopyCode(), "copyCode", 50);
        validateCopyStatus(bookCopy.getCopyStatus());

        try {
            if (!repository.exists(bookCopy.getCopyId())) {
                throw new IllegalArgumentException(
                        "Không tìm thấy bản sao sách với Copy ID: " + bookCopy.getCopyId());
            }
            int affected = repository.update(bookCopy);
            if (affected == 0) {
                throw new IllegalStateException("Không có dữ liệu bản sao nào được cập nhật");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể cập nhật bản sao sách với Copy ID: " + bookCopy.getCopyId(),
                    exception);
        }
    }

    public void deleteById(String copyId) {
        ValidationUtil.requireText(copyId, "copyId", 5);
        try {
            if (!repository.exists(copyId)) {
                throw new IllegalArgumentException(
                        "Không tìm thấy bản sao sách với Copy ID: " + copyId);
            }
            int affected = repository.deleteById(copyId);
            if (affected == 0) {
                throw new IllegalStateException("Không có dữ liệu bản sao nào được xóa");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể xóa bản sao sách với Copy ID: " + copyId, exception);
        }
    }

    private static void validateCopyStatus(String status) {
        ValidationUtil.oneOf(
                status, "copyStatus", AVAILABLE, MAINTENANCE, RETIRED);
    }
}