package Services;

import Repositories.BorrowRepository;
import Repositories.BorrowingRuleRepository;
import Repositories.ReaderRepository;
import Utilities.DateUtil;
import Utilities.ValidationUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

import Models.BorrowDetail;
import Models.BorrowSlip;
import Models.BorrowingRule;
import Models.Reader;
import Models.RenewalRequest;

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
        this.authService = Objects.requireNonNull(authService, "Object Auth Service không được null");
        this.readerRepository =
                Objects.requireNonNull(readerRepository, "Object Reader Repository không được null");
        this.borrowRepository =
                Objects.requireNonNull(borrowRepository, "Object Borrow Repository không được null");
        this.ruleRepository =
                Objects.requireNonNull(ruleRepository, "Object BorrowingRule Repository không được null");
    }

    public BorrowDetail borrowBook(String bookId) {
        return borrowBook(bookId, DateUtil.today());
    }

    public BorrowDetail borrowBook(String bookId, LocalDate borrowDate) {
        authService.requireReader();
        String readerId = authService.getCurrentUserId()
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy ID độc giả từ người dùng hiện tại"));
        ValidationUtil.requireText(bookId, "bookId", 20);
        LocalDate effectiveBorrowDate = borrowDate == null ? DateUtil.today() : borrowDate;
        return createRequest(readerId, bookId, effectiveBorrowDate);
    }

    private BorrowDetail createRequest(String readerId, String bookId, LocalDate borrowDate) {
        try {
            Reader reader = readerRepository.findById(readerId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Không tìm thấy độc giả: " + readerId));
            if (!"active".equals(reader.getStatus())) {
                throw new IllegalStateException("Tài khoản độc giả không hoạt động");
            }

            validateBorrowDate(borrowDate, DateUtil.today());
            String existingSlipStatus = borrowRepository
                    .findActiveSlipStatus(readerId, bookId)
                    .orElse(null);
            if ("pending".equals(existingSlipStatus)) {
                throw new IllegalStateException(
                        "Yêu cầu mượn của độc giả đang chờ duyệt");
            }
            if ("approved".equals(existingSlipStatus)
                    || "borrowed".equals(existingSlipStatus)) {
                throw new IllegalStateException(
                        "Độc giả không được mượn nhiều hơn 1 bản sao của cùng một tựa sách");
            }
            if (existingSlipStatus != null) {
                throw new IllegalStateException(
                        "Không thể gửi yêu cầu mượn: trạng thái phiếu mượn không hợp lệ");
            }

            Repositories.BorrowRepository.BookAvailability availability =
                    borrowRepository.findBookAvailability(bookId)
                            .orElseThrow(() -> new IllegalArgumentException(
                                    "Không tìm thấy tựa sách: " + bookId));
            if (!"active".equals(availability.getBookStatus())) {
                throw new IllegalStateException("Tựa sách không hoạt động");
            }
            if (availability.getAvailableCopies() < 1
                    || availability.getAvailableCopyId() == null) {
                throw new IllegalStateException("Tựa sách hiện không còn bản sao khả dụng");
            }
            String availableCopyId = availability.getAvailableCopyId();
            validateMinimumAge(reader, availableCopyId);
            LocalDateTime borrowedAt = borrowDate.atStartOfDay();
            BorrowingRule rule = findCurrentRule(readerId, borrowedAt);
            LocalDateTime dueAt = DateUtil.addDays(borrowedAt, rule.getLoanDays());
            String slipId = borrowRepository.createSlip(
                    readerId, bookId, availableCopyId, borrowedAt, dueAt);
            return findSlipDetail(slipId);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể gửi yêu cầu mượn cho tựa sách với ID: " + bookId
                            + ". Nguyên nhân từ cơ sở dữ liệu: " + exception.getMessage(),
                    exception);
        }
    }

    public void approveBorrowRequest(String slipId) {
        authService.requireLibrarian();
        String reviewerId = authService.getCurrentUserId()
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy ID thủ thư từ người dùng hiện tại"));
        ValidationUtil.requireText(slipId, "slipId", 30);
        try {
            Models.BorrowSlip slip = findSlip(slipId);
            requireSlipStatus(slip, "pending");
            Reader reader = findActiveReader(slip.getReaderId());
            BorrowingRule rule = findCurrentRule(slip.getReaderId(), DateUtil.now());
            validateBorrowingLimit(slip.getReaderId(), rule.getMaxBooks());
            Models.BorrowDetail detail = findSlipDetail(slipId);
            validateMinimumAge(reader, detail.getCopyId());
            validateCopyStatus(detail.getCopyId(), "pending");
            if (borrowRepository.approveRequest(slipId, reviewerId) == 0) {
                throw new IllegalStateException(
                        "Không thể phê duyệt: yêu cầu hoặc bản sao đã được cập nhật");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể phê duyệt yêu cầu mượn: " + slipId + ". Nguyên nhân từ cơ sở dữ liệu: " + exception.getMessage(), exception);
        }
    }

    public void rejectBorrowRequest(String slipId, String note) {
        authService.requireLibrarian();
        String reviewerId = authService.getCurrentUserId()
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy ID thủ thư từ người dùng hiện tại"));
        ValidationUtil.requireText(slipId, "slipId", 30);
        ValidationUtil.requireText(note, "note", 500);
        try {
            requireSlipStatus(findSlip(slipId), "pending");
            if (borrowRepository.rejectRequest(slipId, reviewerId, note) == 0) {
                throw new IllegalStateException("Yêu cầu mượn đã được xử lý");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể từ chối yêu cầu mượn: " + slipId, exception);
        }
    }

    public void confirmBorrowed(String slipId) {
        authService.requireLibrarian();
        ValidationUtil.requireText(slipId, "slipId", 30);
        try {
            Models.BorrowSlip slip = findSlip(slipId);
            requireSlipStatus(slip, "approved");
            findActiveReader(slip.getReaderId());
            Models.BorrowDetail detail = findSlipDetail(slipId);
            validateCopyStatus(detail.getCopyId(), "reserved");
            if (borrowRepository.confirmDelivery(slipId) == 0) {
                throw new IllegalStateException(
                        "Không thể xác nhận giao sách: phiếu hoặc bản sao đã thay đổi");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể xác nhận đã giao sách cho phiếu: " + slipId, exception);
        }
    }

    public List<BorrowSlip> getPendingBorrowRequests() {
        return findBorrowSlipsByStatus("pending");
    }

    public List<BorrowSlip> getApprovedBorrowRequests() {
        return findBorrowSlipsByStatus("approved");
    }

    public List<BorrowSlip> getReturnableBorrowSlips() {
        authService.requireLibrarian();
        try {
            return borrowRepository.findReturnableBorrowSlips();
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải danh sách phiếu cần xác nhận trả", exception);
        }
    }

    public List<String> getCurrentReaderNeverReturnedBookTitles() {
        authService.roleValidate("Reader");
        String readerId = authService.getCurrentUserId()
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy ID độc giả từ người dùng hiện tại"));
        try {
            return borrowRepository.findNeverReturnedBookTitles(readerId);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể tải danh sách tựa sách chưa trả", exception);
        }
    }

    public void processOverdueBorrowSlips() {
        try {
            borrowRepository.processOverdueBorrowSlips(DateUtil.today());
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể cập nhật trạng thái phiếu mượn quá hạn", exception);
        }
    }

    public List<BorrowSlip> getCurrentReaderBorrowRequests() {
        authService.requireReader();
        String readerId = authService.getCurrentUserId()
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy ID độc giả từ người dùng hiện tại"));
        try {
            return borrowRepository.findByReaderId(readerId);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể tải danh sách yêu cầu mượn của độc giả", exception);
        }
    }

    public List<BorrowDetail> getCurrentReaderActiveBorrows() {
        authService.requireReader();
        String readerId = authService.getCurrentUserId()
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy ID độc giả từ người dùng hiện tại"));
        try {
            findActiveReader(readerId);
            return borrowRepository.findActiveBorrowsByReader(readerId);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể tải các bản sao đang được độc giả mượn", exception);
        }
    }

    public RenewalRequest requestRenewal(String copyId, int extensionDays) {
        authService.requireReader();
        String readerId = authService.getCurrentUserId().orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy ID độc giả từ người dùng hiện tại"));
        ValidationUtil.requireText(copyId, "copyId", 5);
        try {
            findActiveReader(readerId);
            BorrowDetail activeBorrow = borrowRepository.findActiveBorrow(copyId, readerId)
                    .orElseThrow(() -> new IllegalStateException(
                            "Không tìm thấy bản sao đang được mượn"));
            if (activeBorrow.getDueAt() == null) {
                throw new IllegalStateException("Phiếu mượn không có ngày đến hạn");
            }

            BorrowingRule rule = findCurrentRule(readerId, DateUtil.now());
            if (rule.getMaxRenewals() == null || rule.getMaxRenewalDays() == null
                    || rule.getMaxRenewals() < 0 || rule.getMaxRenewalDays() < 1) {
                throw new IllegalStateException(
                        "Quy định gia hạn trong cơ sở dữ liệu không hợp lệ");
            }
            if (extensionDays < 1) {
                throw new IllegalArgumentException(
                        "Số ngày gia hạn phải lớn hơn 0");
            }
            String rejectionReason = renewalRuleViolation(activeBorrow, rule, extensionDays);
            String status = rejectionReason == null ? "pending" : "reject";
            LocalDateTime requestedAt = DateUtil.now();
            long requestId = borrowRepository.createRenewalRequest(
                    activeBorrow.getDetailId(),
                    activeBorrow.getSlipId(),
                    activeBorrow.getCopyId(),
                    readerId,
                    extensionDays,
                    status,
                    rejectionReason);
            if (requestId == 0) {
                throw new IllegalStateException(
                        "Không thể gửi yêu cầu gia hạn: phiếu mượn đã thay đổi hoặc đã được trả");
            }
            return new RenewalRequest(
                    requestId,
                    activeBorrow.getDetailId(),
                    activeBorrow.getSlipId(),
                    activeBorrow.getCopyId(),
                    readerId,
                    readerId,
                    extensionDays,
                    status,
                    rejectionReason,
                    requestedAt,
                    null,
                    "reject".equals(status) ? requestedAt : null);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể gửi yêu cầu gia hạn cho bản sao với ID: " + copyId, exception);
        }
    }

    public List<RenewalRequest> getPendingRenewalRequests() {
        authService.requireLibrarian();
        try {
            return borrowRepository.findPendingRenewalRequests();
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể tải danh sách yêu cầu gia hạn đang chờ xử lý", exception);
        }
    }

    public List<RenewalRequest> getCurrentReaderRenewalRequests() {
        authService.requireReader();
        String readerId = authService.getCurrentUserId()
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy ID độc giả từ người dùng hiện tại"));
        try {
            return borrowRepository.findRenewalRequestsByReaderId(readerId);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể tải danh sách yêu cầu gia hạn của độc giả", exception);
        }
    }

    public void approveRenewalRequest(long requestId) {
        authService.requireLibrarian();
        String librarianId = authService.getCurrentUserId().orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy ID thủ thư từ người dùng hiện tại"));
        if (requestId < 1) {
            throw new IllegalArgumentException("requestId phải lớn hơn 0");
        }
        try {
            RenewalRequest request = borrowRepository.findRenewalRequestById(requestId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Không tìm thấy yêu cầu gia hạn: " + requestId));
            if (!"pending".equals(request.getRequestStatus())) {
                throw new IllegalStateException("Yêu cầu gia hạn đã được xử lý");
            }

            BorrowDetail activeBorrow = borrowRepository.findActiveBorrow(
                            request.getCopyId(), request.getReaderId())
                    .orElse(null);
            if (activeBorrow == null
                    || !request.getDetailId().equals(activeBorrow.getDetailId())) {
                autoRejectRenewalRequest(
                        request, "Khoản mượn không còn đủ điều kiện gia hạn");
                throw new IllegalStateException(
                        "Yêu cầu gia hạn tự động bị từ chối vì khoản mượn không còn hiệu lực");
            }
            if (activeBorrow.getDueAt() == null) {
                autoRejectRenewalRequest(request, "Phiếu mượn không có ngày đến hạn");
                throw new IllegalStateException(
                        "Yêu cầu gia hạn tự động bị từ chối vì thiếu ngày đến hạn");
            }

            Reader reader = readerRepository.findById(request.getReaderId()).orElse(null);
            if (reader == null || !"active".equals(reader.getStatus())) {
                autoRejectRenewalRequest(request, "Tài khoản độc giả không hoạt động");
                throw new IllegalStateException(
                        "Yêu cầu gia hạn tự động bị từ chối vì tài khoản độc giả không hoạt động");
            }

            BorrowingRule rule = findCurrentRule(request.getReaderId(), DateUtil.now());
            String rejectionReason = renewalRuleViolation(
                    activeBorrow, rule, request.getExtensionDays());
            if (rejectionReason != null) {
                autoRejectRenewalRequest(request, rejectionReason);
                throw new IllegalStateException(
                        "Yêu cầu gia hạn tự động bị từ chối: " + rejectionReason);
            }

            LocalDateTime newDueAt =
                    DateUtil.addDays(activeBorrow.getDueAt(), request.getExtensionDays());
            if (borrowRepository.approveRenewalRequest(
                    request,
                    librarianId,
                    activeBorrow.getRenewalCount(),
                    rule.getMaxRenewals(),
                    newDueAt) == 0) {
                autoRejectRenewalRequest(request, "Khoản mượn đã thay đổi trước khi duyệt");
                throw new IllegalStateException(
                        "Yêu cầu gia hạn tự động bị từ chối vì khoản mượn đã thay đổi");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể phê duyệt yêu cầu gia hạn: " + requestId, exception);
        }
    }

    public void rejectRenewalRequest(long requestId, String note) {
        authService.requireLibrarian();
        String librarianId = authService.getCurrentUserId().orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy ID thủ thư từ người dùng hiện tại"));
        if (requestId < 1) {
            throw new IllegalArgumentException("requestId phải lớn hơn 0");
        }
        ValidationUtil.requireText(note, "note", 500);
        try {
            RenewalRequest request = borrowRepository.findRenewalRequestById(requestId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Không tìm thấy yêu cầu gia hạn: " + requestId));
            if (!"pending".equals(request.getRequestStatus())) {
                throw new IllegalStateException("Yêu cầu gia hạn đã được xử lý");
            }
            if (borrowRepository.rejectRenewalRequest(request, librarianId, note) == 0) {
                throw new IllegalStateException(
                        "Không thể từ chối: yêu cầu không tồn tại hoặc đã được xử lý");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể từ chối yêu cầu gia hạn: " + requestId, exception);
        }
    }

    public void returnCopy(String copyId, String condition, String note) {
        authService.requireLibrarian();
        String librarianId = authService.getCurrentUserId()
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy ID thủ thư từ người dùng hiện tại"));
        ValidationUtil.requireText(copyId, "copyId", 5);
        ValidationUtil.oneOf(condition, "condition", "good", "damaged", "lost");
        ValidationUtil.optionalText(note, "note", 500);
        try {
            BorrowDetail activeBorrow = borrowRepository.findActiveBorrow(copyId, null)
                    .orElseThrow(() -> new IllegalStateException(
                            "Không tìm thấy bản sao đang được mượn hoặc sách đã được trả"));
            returnBorrowSlip(
                    activeBorrow.getSlipId(), librarianId, condition, note);
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tìm phiếu mượn của bản sao: " + copyId, exception);
        }
    }

    public void returnBorrowSlip(String slipId, String condition, String note) {
        authService.requireLibrarian();
        String librarianId = authService.getCurrentUserId()
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy ID thủ thư từ người dùng hiện tại"));
        ValidationUtil.requireText(slipId, "slipId", 30);
        ValidationUtil.oneOf(condition, "condition", "good", "damaged", "lost");
        ValidationUtil.optionalText(note, "note", 500);
        returnBorrowSlip(slipId, librarianId, condition, note);
    }

    private void returnBorrowSlip(
            String slipId, String confirmedById, String condition, String note) {
        try {
            BorrowSlip slip = findSlip(slipId);
            if (!List.of("borrowed", "overdue", "never_returned").contains(slip.getSlipStatus())) {
                throw new IllegalStateException("Phiếu mượn không ở trạng thái có thể xác nhận trả");
            }
            BorrowDetail activeBorrow = borrowRepository.findDetailBySlipId(slipId)
                    .filter(detail -> detail.getReturnedAt() == null)
                    .orElseThrow(() -> new IllegalStateException(
                            "Không tìm thấy chi tiết sách chưa được trả"));
            if (activeBorrow.getDueAt() == null) {
                throw new IllegalStateException("Phiếu mượn không có ngày đến hạn");
            }
            LocalDateTime returnedAt = DateUtil.now();
            long daysOverdue = Math.max(
                    0, ChronoUnit.DAYS.between(
                            activeBorrow.getDueAt().toLocalDate(), returnedAt.toLocalDate()));
            String returnNote = daysOverdue > 0
                    ? "Trả quá hạn " + daysOverdue + " ngày"
                    : "Trả đúng hạn";
            int maximumAdditionalNoteLength = Math.max(0, 500 - returnNote.length() - 2);
            ValidationUtil.optionalText(note, "note", maximumAdditionalNoteLength);
            if (note != null && !note.trim().isEmpty()) {
                returnNote += "; " + note.trim();
            }
            int affected = borrowRepository.returnCopy(
                    activeBorrow.getDetailId(), slipId, activeBorrow.getCopyId(),
                    slip.getReaderId(), slip.getBookTitle(),
                    confirmedById, condition, copyStatusForCondition(condition),
                    returnNote, returnedAt, daysOverdue);
            if (affected == 0) {
                throw new IllegalStateException("Không có dữ liệu mượn/trả nào được cập nhật");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể ghi nhận trả phiếu mượn: " + slipId, exception);
        }
    }

    private Models.BorrowSlip findSlip(String slipId) throws SQLException {
        return borrowRepository.findSlipById(slipId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy phiếu mượn: " + slipId));
    }

    private List<BorrowSlip> findBorrowSlipsByStatus(String status) {
        authService.requireLibrarian();
        try {
            return borrowRepository.findBySlipStatus(status);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể tải danh sách phiếu mượn ở trạng thái " + status, exception);
        }
    }

    private Models.BorrowDetail findSlipDetail(String slipId) throws SQLException {
        return borrowRepository.findDetailBySlipId(slipId)
                .orElseThrow(() -> new IllegalStateException(
                        "Phiếu mượn không có chi tiết bản sao: " + slipId));
    }

    private Reader findActiveReader(String readerId) throws SQLException {
        Reader reader = readerRepository.findById(readerId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy độc giả: " + readerId));
        if (!"active".equals(reader.getStatus())) {
            throw new IllegalStateException("Tài khoản độc giả không hoạt động");
        }
        return reader;
    }

    private void requireSlipStatus(Models.BorrowSlip slip, String expectedStatus) {
        if (!expectedStatus.equals(slip.getSlipStatus())) {
            throw new IllegalStateException(
                    "Phiếu mượn phải ở trạng thái " + expectedStatus
                            + " nhưng hiện là " + slip.getSlipStatus());
        }
    }

    private void autoRejectRenewalRequest(RenewalRequest request, String note) throws SQLException {
        if (borrowRepository.rejectRenewalRequest(request, null, note) == 0) {
            throw new IllegalStateException(
                    "Không thể tự động từ chối: yêu cầu gia hạn đã được xử lý");
        }
    }

    private static String renewalRuleViolation(
            BorrowDetail activeBorrow, BorrowingRule rule, int extensionDays) {
        if (rule.getMaxRenewals() == null || rule.getMaxRenewalDays() == null
                || rule.getMaxRenewals() < 0 || rule.getMaxRenewalDays() < 1) {
            throw new IllegalStateException(
                    "Quy định gia hạn trong cơ sở dữ liệu không hợp lệ");
        }
        if (extensionDays > rule.getMaxRenewalDays()) {
            return "Số ngày gia hạn vượt quá giới hạn cho phép";
        }
        if (activeBorrow.getRenewalCount() >= rule.getMaxRenewals()) {
            return "Độc giả đã sử dụng hết số lần gia hạn cho phép";
        }

        long daysUntilDue = DateUtil.daysBetween(
                DateUtil.today(), activeBorrow.getDueAt().toLocalDate());
        if (daysUntilDue < 0) {
            return "Không thể gia hạn phiếu đã trễ hạn";
        }
        if (daysUntilDue > 2) {
            return "Chỉ được gia hạn khi còn tối đa 2 ngày đến hạn trả";
        }
        return null;
    }

    private BorrowingRule findCurrentRule(String readerId, LocalDateTime at)
            throws SQLException {
        String readerType = readerRepository.hasActiveSubscription(readerId, at)
                ? SUBSCRIBER : REGULAR;
        return ruleRepository.findActiveByReaderType(readerType)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy quy định mượn cho nhóm: " + readerType));
    }

    private static void validateBorrowDate(LocalDate borrowDate, LocalDate createdDate) {
        if (!DateUtil.isWithinInclusiveRange(
                borrowDate, createdDate, DateUtil.addDays(createdDate, 7))) {
            throw new IllegalArgumentException(
                    "Ngày mượn phải nằm trong khoảng từ hôm nay đến 7 ngày tiếp theo");
        }
    }

    private void validateBorrowingLimit(String readerId, int maximumBooks)
            throws SQLException {
        int activeSlips = borrowRepository.countActiveSlips(readerId);
        if (activeSlips >= maximumBooks) {
            throw new IllegalStateException("Độc giả đã đạt giới hạn số sách được mượn");
        }
    }

    private void validateCopyStatus(String copyId, String expectedCopyStatus)
            throws SQLException {
        Repositories.BorrowRepository.CopyAvailability availability =
                borrowRepository.findCopyAvailability(copyId)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Không tìm thấy bản sao: " + copyId));
        if (!"active".equals(availability.getBookStatus())) {
            throw new IllegalStateException("Tựa sách không hoạt động");
        }
        if (!expectedCopyStatus.equals(availability.getCopyStatus())) {
            throw new IllegalStateException(
                    "Bản sao không ở trạng thái " + expectedCopyStatus);
        }
    }

    private static String copyStatusForCondition(String condition) {
        switch (condition) {
            case "good":
                return "available";
            case "damaged":
                return "maintenance";
            case "lost":
                return "retired";
            default:
                throw new IllegalArgumentException("Tình trạng trả sách không hợp lệ");
        }
    }

    private void validateMinimumAge(Reader reader, String copyId) throws SQLException {
        OptionalInt bookMinimumAge = borrowRepository.findMinimumAgeForCopy(copyId);
        if (bookMinimumAge.isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy bản sao: " + copyId);
        }

        int requiredAge = bookMinimumAge.getAsInt();
        if (requiredAge == 0) {
            return;
        }
        if (reader.getDob() == null) {
            throw new IllegalStateException("Độc giả cần cập nhật ngày tháng năm sinh để mượn sách này.");
        }

        int readerAge = DateUtil.calculateAge(reader.getDob(), DateUtil.today());
        if (readerAge < requiredAge) {
            throw new IllegalStateException(
                    "Độc giả chưa đủ tuổi để mượn sách này.");
        }
    }
}