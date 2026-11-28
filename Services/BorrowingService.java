package Services;

import Repositories.BorrowRepository;
import Repositories.BorrowingRuleRepository;
import Repositories.ReaderRepository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.Objects;
import java.util.OptionalInt;

import Models.BorrowDetail;
import Models.BorrowSlip;
import Models.BorrowingRule;
import Models.Reader;

public class BorrowingService {
    private static final String REGULAR = "regular";
    private static final String SUBSCRIBER = "subscriber";

    private final AuthService authService;
    private final ReaderRepository readerRepository;
    private final BorrowRepository borrowRepository;
    private final BorrowingRuleRepository ruleRepository;

    public BorrowingService(AuthService authService) {
        this(authService, new ReaderRepository(),
                new BorrowRepository(), new BorrowingRuleRepository());
    }

    public BorrowingService(
            AuthService authService,
            ReaderRepository readerRepository,
            BorrowRepository borrowRepository,
            BorrowingRuleRepository ruleRepository) {
        this.authService = Objects.requireNonNull(authService, "authService không được null");
        this.readerRepository =
                Objects.requireNonNull(readerRepository, "readerRepository không được null");
        this.borrowRepository =
                Objects.requireNonNull(borrowRepository, "borrowRepository không được null");
        this.ruleRepository =
                Objects.requireNonNull(ruleRepository, "ruleRepository không được null");
    }

    public BorrowDetail borrowCopy(String copyId) {
        ServiceValidator.requireText(copyId, "copyId", 5);
        String readerId = authService.requireReader();
        return createBorrow(readerId, copyId, "auto");
    }

    public BorrowDetail borrowCopyAsLibrarian(String readerId, String copyId) {
        ServiceValidator.requireText(readerId, "readerId", 30);
        ServiceValidator.requireText(copyId, "copyId", 5);
        String librarianId = authService.requireLibrarian();
        return createBorrow(readerId, copyId, librarianId);
    }

    private BorrowDetail createBorrow(String readerId, String copyId, String createdBy) {
        try {
            Reader reader = readerRepository.findById(readerId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Không tìm thấy độc giả: " + readerId));
            if (!"active".equals(reader.getStatus())) {
                throw new IllegalStateException("Tài khoản độc giả không hoạt động");
            }

            LocalDateTime now = LocalDateTime.now();
            String readerType = borrowRepository.hasActiveSubscription(readerId, now)
                    ? SUBSCRIBER : REGULAR;
            BorrowingRule rule = ruleRepository.findActiveByReaderType(readerType)
                    .orElseThrow(() -> new IllegalStateException(
                            "Không tìm thấy quy định mượn cho nhóm: " + readerType));
            validateMinimumAge(reader, rule, copyId);

            BorrowSlip slip = new BorrowSlip();
            slip.setSlipId(borrowRepository.getNextSlipId());
            slip.setReaderId(readerId);
            slip.setCreatedBy(createdBy);
            slip.setBorrowedAt(now);
            slip.setSlipStatus("open");

            BorrowDetail detail = new BorrowDetail();
            detail.setDetailId(borrowRepository.getNextDetailId());
            detail.setSlipId(slip.getSlipId());
            detail.setCopyId(copyId);
            detail.setDueAt(now.plusDays(rule.getLoanDays()));

            borrowRepository.createLoan(slip, detail, rule.getMaxBooks());
            return detail;
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể tạo lượt mượn cho bản sao: " + copyId, exception);
        }
    }

    public void returnCopy(String copyId, String condition, String note) {
        ServiceValidator.requireText(copyId, "copyId", 5);
        ServiceValidator.oneOf(condition, "condition", "good", "damaged", "lost");
        ServiceValidator.optionalText(note, "note", 500);
        String readerId = authService.requireReader();
        returnCopy(copyId, readerId, readerId, condition, note);
    }

    public void returnCopyAsLibrarian(
            String readerId, String copyId, String condition, String note) {
        ServiceValidator.requireText(readerId, "readerId", 30);
        ServiceValidator.requireText(copyId, "copyId", 5);
        ServiceValidator.oneOf(condition, "condition", "good", "damaged", "lost");
        ServiceValidator.optionalText(note, "note", 500);
        String librarianId = authService.requireLibrarian();
        returnCopy(copyId, readerId, librarianId, condition, note);
    }

    private void returnCopy(
            String copyId, String readerId, String confirmedById, String condition, String note) {
        try {
            borrowRepository.returnCopy(
                    copyId, readerId, confirmedById, condition, note, LocalDateTime.now());
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể ghi nhận trả bản sao: " + copyId, exception);
        }
    }

    private void validateMinimumAge(
            Reader reader, BorrowingRule rule, String copyId) throws SQLException {
        OptionalInt bookMinimumAge = borrowRepository.findMinimumAgeForCopy(copyId);
        if (bookMinimumAge.isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy bản sao: " + copyId);
        }

        int requiredAge = Math.max(
                bookMinimumAge.getAsInt(), rule.getMinAgeForRestrictedBooks());
        if (requiredAge == 0) {
            return;
        }
        if (reader.getDob() == null) {
            throw new IllegalStateException("Độc giả cần có ngày sinh để mượn sách giới hạn tuổi");
        }

        int readerAge = Period.between(reader.getDob(), LocalDate.now()).getYears();
        if (readerAge < requiredAge) {
            throw new IllegalStateException(
                    "Độc giả chưa đủ tuổi tối thiểu để mượn sách này");
        }
    }
}
