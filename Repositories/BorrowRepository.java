package Repositories;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.OptionalInt;

import Models.BorrowDetail;
import Models.BorrowSlip;
import Models.RenewalRequest;

public class BorrowRepository {
    public List<BorrowSlip> all() throws SQLException {
        String sql = borrowSlipSelect() + "ORDER BY s.slip_id";
        List<BorrowSlip> borrowSlips = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
              ResultSet resultSet = statement.executeQuery()) {
             while (resultSet.next()) {
                 borrowSlips.add(readBorrowSlip(resultSet));
             }
        }
        return borrowSlips;
    }

    public List<BorrowSlip> findBySlipStatus(String slipStatus) throws SQLException {
        String sql = borrowSlipSelect() + "WHERE s.slip_status = ? ORDER BY s.slip_id";
        List<BorrowSlip> borrowSlips = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, slipStatus);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    borrowSlips.add(readBorrowSlip(resultSet));
                }
            }
        }
        return borrowSlips;
    }

    public List<BorrowSlip> findReturnableBorrowSlips() throws SQLException {
        String sql = borrowSlipSelect()
                + "WHERE s.slip_status IN ('borrowed', 'overdue', 'never_returned') "
                + "AND d.returned_at IS NULL ORDER BY d.due_at, s.slip_id";
        List<BorrowSlip> borrowSlips = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                borrowSlips.add(readBorrowSlip(resultSet));
            }
        }
        return borrowSlips;
    }

    public List<BorrowSlip> findByReaderId(String readerId) throws SQLException {
        String sql = borrowSlipSelect() + "WHERE s.reader_id = ? "
                + "ORDER BY s.borrowed_at DESC, s.slip_id DESC";
        List<BorrowSlip> borrowSlips = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, readerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    borrowSlips.add(readBorrowSlip(resultSet));
                }
            }
        }
        return borrowSlips;
    }

    private static BorrowSlip readBorrowSlip(ResultSet resultSet) throws SQLException {
        Timestamp borrowedAt = resultSet.getTimestamp("borrowed_at");
        Timestamp dueAt = resultSet.getTimestamp("due_at");
        Timestamp returnedAt = resultSet.getTimestamp("returned_at");
        BorrowSlip slip = new BorrowSlip(
                resultSet.getString("slip_id"),
                resultSet.getString("reader_id"),
                resultSet.getString("review_by"),
                borrowedAt == null ? null : borrowedAt.toLocalDateTime(),
                resultSet.getString("slip_status"),
                resultSet.getString("note"));
        slip.setDueAt(dueAt == null ? null : dueAt.toLocalDateTime());
        slip.setReturnedAt(returnedAt == null ? null : returnedAt.toLocalDateTime());
        slip.setBookTitle(resultSet.getString("book_title"));
        return slip;
    }

    private static String borrowSlipSelect() {
        return "SELECT s.slip_id, s.reader_id, s.review_by, s.borrowed_at, "
                + "s.slip_status, s.note, b.title AS book_title, d.due_at, d.returned_at "
                + "FROM borrow_slip s "
                + "LEFT JOIN borrow_detail d ON d.slip_id = s.slip_id "
                + "LEFT JOIN book_copy bc ON bc.copy_id = d.copy_id "
                + "LEFT JOIN book b ON b.book_id = bc.book_id ";
    }

    public OptionalInt findMinimumAgeForCopy(String copyId) throws SQLException {
        String sql = "SELECT b.min_reader_age FROM book_copy bc "
                + "JOIN book b ON b.book_id = bc.book_id WHERE bc.copy_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, copyId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? OptionalInt.of(resultSet.getInt("min_reader_age"))
                        : OptionalInt.empty();
            }
        }
    }

    public int countActiveSlips(String readerId) throws SQLException {
        String sql = "SELECT COUNT(DISTINCT s.slip_id) FROM borrow_slip s "
                + "WHERE s.reader_id = ? "
                + "AND s.slip_status IN ('approved', 'borrowed', 'overdue', 'never_returned')";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, readerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    public java.util.Optional<CopyAvailability> findCopyAvailability(String copyId)
            throws SQLException {
        String sql = "SELECT b.status AS book_status, bc.copy_status, "
                + "(SELECT COUNT(*) FROM book_copy available_copy "
                + "WHERE available_copy.book_id = b.book_id "
                + "AND available_copy.copy_status = 'available' "
                + "AND NOT EXISTS (SELECT 1 FROM borrow_detail d "
                + "JOIN borrow_slip s ON s.slip_id = d.slip_id "
                + "WHERE d.copy_id = available_copy.copy_id "
                + "AND d.returned_at IS NULL "
                + "AND s.slip_status IN ('borrowed', 'overdue', 'never_returned'))) "
                + "AS available_copies, "
                + "(SELECT available_copy.copy_id FROM book_copy available_copy "
                + "WHERE available_copy.book_id = b.book_id "
                + "AND available_copy.copy_status = 'available' "
                + "AND NOT EXISTS (SELECT 1 FROM borrow_detail d "
                + "JOIN borrow_slip s ON s.slip_id = d.slip_id "
                + "WHERE d.copy_id = available_copy.copy_id "
                + "AND d.returned_at IS NULL "
                + "AND s.slip_status IN ('borrowed', 'overdue', 'never_returned')) "
                + "ORDER BY available_copy.copy_id LIMIT 1) AS available_copy_id "
                + "FROM book_copy bc JOIN book b ON b.book_id = bc.book_id "
                + "WHERE bc.copy_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, copyId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? java.util.Optional.of(new CopyAvailability(
                                resultSet.getString("book_status"),
                                resultSet.getString("copy_status"),
                                resultSet.getInt("available_copies"),
                                resultSet.getString("available_copy_id")))
                        : java.util.Optional.empty();
            }
        }
    }

    public java.util.Optional<BookAvailability> findBookAvailability(String bookId)
            throws SQLException {
        String sql = "SELECT b.status AS book_status, "
                + "(SELECT COUNT(*) FROM book_copy available_copy "
                + "WHERE available_copy.book_id = b.book_id "
                + "AND available_copy.copy_status = 'available' "
                + "AND NOT EXISTS (SELECT 1 FROM borrow_detail d "
                + "JOIN borrow_slip s ON s.slip_id = d.slip_id "
                + "WHERE d.copy_id = available_copy.copy_id "
                + "AND d.returned_at IS NULL "
                + "AND s.slip_status IN ('borrowed', 'overdue', 'never_returned'))) "
                + "AS available_copies, "
                + "(SELECT available_copy.copy_id FROM book_copy available_copy "
                + "WHERE available_copy.book_id = b.book_id "
                + "AND available_copy.copy_status = 'available' "
                + "AND NOT EXISTS (SELECT 1 FROM borrow_detail d "
                + "JOIN borrow_slip s ON s.slip_id = d.slip_id "
                + "WHERE d.copy_id = available_copy.copy_id "
                + "AND d.returned_at IS NULL "
                + "AND s.slip_status IN ('borrowed', 'overdue', 'never_returned')) "
                + "ORDER BY available_copy.copy_id LIMIT 1) AS available_copy_id "
                + "FROM book b WHERE b.book_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, bookId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? java.util.Optional.of(new BookAvailability(
                                resultSet.getString("book_status"),
                                resultSet.getInt("available_copies"),
                                resultSet.getString("available_copy_id")))
                        : java.util.Optional.empty();
            }
        }
    }

    public java.util.Optional<String> findActiveSlipStatus(String readerId, String bookId)
            throws SQLException {
        String sql = "SELECT s.slip_status FROM borrow_slip s "
                + "JOIN borrow_detail d ON d.slip_id = s.slip_id "
                + "JOIN book_copy bc ON bc.copy_id = d.copy_id "
                + "WHERE s.reader_id = ? AND bc.book_id = ? "
                + "AND s.slip_status NOT IN ('returned', 'reject') "
                + "ORDER BY s.requested_at DESC, s.slip_id DESC LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, readerId);
            statement.setString(2, bookId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? java.util.Optional.of(resultSet.getString("slip_status"))
                        : java.util.Optional.empty();
            }
        }
    }

    public boolean exists(String copyId) throws SQLException {
        String sql = "SELECT 1 FROM book_copy WHERE copy_id = ? LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, copyId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public java.util.Optional<BorrowDetail> findActiveBorrow(
            String copyId, String readerId) throws SQLException {
        String sql = "SELECT d.detail_id, d.slip_id, d.copy_id, d.due_at, "
                + "d.renewal_count, d.returned_at, d.return_condition, "
                + "d.return_confirmed_by, d.note "
                + "FROM borrow_detail d "
                + "JOIN borrow_slip s ON s.slip_id = d.slip_id "
                + "WHERE d.copy_id = ? AND (? IS NULL OR s.reader_id = ?) "
                + "AND s.slip_status IN ('borrowed', 'overdue', 'never_returned') "
                + "AND d.returned_at IS NULL "
                + "ORDER BY d.due_at LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, copyId);
            statement.setString(2, readerId);
            statement.setString(3, readerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return java.util.Optional.empty();
                }
                return java.util.Optional.of(readBorrowDetail(resultSet));
            }
        }
    }

    public List<String> findNeverReturnedBookTitles(String readerId) throws SQLException {
        String sql = "SELECT DISTINCT b.title FROM borrow_slip s "
                + "JOIN borrow_detail d ON d.slip_id = s.slip_id "
                + "JOIN book_copy bc ON bc.copy_id = d.copy_id "
                + "JOIN book b ON b.book_id = bc.book_id "
                + "WHERE s.reader_id = ? AND s.slip_status = 'never_returned' "
                + "AND d.returned_at IS NULL ORDER BY b.title";
        List<String> titles = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, readerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    titles.add(resultSet.getString("title"));
                }
            }
        }
        return titles;
    }

    public List<BorrowDetail> findActiveBorrowsByReader(String readerId) throws SQLException {
        String sql = "SELECT d.detail_id, d.slip_id, d.copy_id, d.due_at, "
                + "d.renewal_count, d.returned_at, d.return_condition, "
                + "d.return_confirmed_by, d.note "
                + "FROM borrow_detail d "
                + "JOIN borrow_slip s ON s.slip_id = d.slip_id "
                + "WHERE s.reader_id = ? AND s.slip_status = 'borrowed' "
                + "AND d.returned_at IS NULL "
                + "ORDER BY d.due_at, d.detail_id";
        List<BorrowDetail> details = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, readerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    details.add(readBorrowDetail(resultSet));
                }
            }
        }
        return details;
    }

    public java.util.Optional<BorrowSlip> findSlipById(String slipId) throws SQLException {
        String sql = borrowSlipSelect() + "WHERE s.slip_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, slipId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return java.util.Optional.empty();
                }
                return java.util.Optional.of(readBorrowSlip(resultSet));
            }
        }
    }

    public java.util.Optional<BorrowDetail> findDetailBySlipId(String slipId)
            throws SQLException {
        String sql = "SELECT detail_id, slip_id, copy_id, due_at, renewal_count, "
                + "returned_at, return_condition, return_confirmed_by, note "
                + "FROM borrow_detail WHERE slip_id = ? ORDER BY detail_id LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, slipId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? java.util.Optional.of(readBorrowDetail(resultSet))
                        : java.util.Optional.empty();
            }
        }
    }

    private static BorrowDetail readBorrowDetail(ResultSet resultSet) throws SQLException {
        Timestamp dueAt = resultSet.getTimestamp("due_at");
        Timestamp returnedAt = resultSet.getTimestamp("returned_at");
        BorrowDetail detail = new BorrowDetail(
                resultSet.getString("detail_id"),
                resultSet.getString("slip_id"),
                resultSet.getString("copy_id"),
                dueAt == null ? null : dueAt.toLocalDateTime(),
                returnedAt == null ? null : returnedAt.toLocalDateTime(),
                resultSet.getString("return_condition"),
                resultSet.getString("return_confirmed_by"),
                resultSet.getString("note"));
        detail.setRenewalCount(resultSet.getInt("renewal_count"));
        return detail;
    }

    public List<RenewalRequest> findPendingRenewalRequests() throws SQLException {
        String sql = renewalRequestSelect()
                + "WHERE r.request_status = 'pending' ORDER BY r.requested_at, r.request_id";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            List<RenewalRequest> requests = new ArrayList<>();
            while (resultSet.next()) {
                requests.add(readRenewalRequest(resultSet));
            }
            return requests;
        }
    }

    public List<RenewalRequest> findRenewalRequestsByReaderId(String readerId)
            throws SQLException {
        String sql = renewalRequestSelect()
                + "WHERE r.reader_id = ? ORDER BY r.requested_at DESC, r.request_id DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, readerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<RenewalRequest> requests = new ArrayList<>();
                while (resultSet.next()) {
                    requests.add(readRenewalRequest(resultSet));
                }
                return requests;
            }
        }
    }

    public java.util.Optional<RenewalRequest> findRenewalRequestById(long requestId)
            throws SQLException {
        String sql = renewalRequestSelect() + "WHERE r.request_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, requestId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? java.util.Optional.of(readRenewalRequest(resultSet))
                        : java.util.Optional.empty();
            }
        }
    }

    public long createRenewalRequest(
            String detailId,
            String slipId,
            String copyId,
            String readerId,
            int extensionDays,
            String status,
            String decisionNote) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String activeDetailSql = "SELECT d.detail_id FROM borrow_detail d "
                        + "JOIN borrow_slip s ON s.slip_id = d.slip_id "
                        + "WHERE d.detail_id = ? AND d.slip_id = ? AND d.copy_id = ? "
                        + "AND s.reader_id = ? "
                        + "AND s.slip_status = 'borrowed' AND d.returned_at IS NULL "
                        + "AND d.due_at IS NOT NULL FOR UPDATE";
                try (PreparedStatement statement = connection.prepareStatement(activeDetailSql)) {
                    statement.setString(1, detailId);
                    statement.setString(2, slipId);
                    statement.setString(3, copyId);
                    statement.setString(4, readerId);
                    try (ResultSet resultSet = statement.executeQuery()) {
                        if (!resultSet.next()) {
                            connection.rollback();
                            return 0;
                        }
                    }
                }

                if ("pending".equals(status)) {
                    String pendingRequestSql = "SELECT 1 FROM renewal_request "
                            + "WHERE detail_id = ? AND request_status = 'pending' "
                            + "LIMIT 1 FOR UPDATE";
                    try (PreparedStatement statement =
                            connection.prepareStatement(pendingRequestSql)) {
                        statement.setString(1, detailId);
                        try (ResultSet resultSet = statement.executeQuery()) {
                            if (resultSet.next()) {
                                throw new IllegalStateException(
                                        "Đã có yêu cầu gia hạn đang chờ xử lý");
                            }
                        }
                    }
                }

                String insertSql = "INSERT INTO renewal_request "
                        + "(detail_id, slip_id, copy_id, reader_id, requested_by, extension_days, "
                        + "request_status, decision_note, decided_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement statement = connection.prepareStatement(
                        insertSql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                    statement.setString(1, detailId);
                    statement.setString(2, slipId);
                    statement.setString(3, copyId);
                    statement.setString(4, readerId);
                    statement.setString(5, readerId);
                    statement.setInt(6, extensionDays);
                    statement.setString(7, status);
                    statement.setString(8, decisionNote);
                    if ("reject".equals(status)) {
                        statement.setTimestamp(9, Timestamp.valueOf(LocalDateTime.now()));
                    } else {
                        statement.setNull(9, java.sql.Types.TIMESTAMP);
                    }
                    statement.executeUpdate();
                    long requestId;
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Không tạo được mã yêu cầu gia hạn");
                        }
                        requestId = keys.getLong(1);
                    }
                    connection.commit();
                    return requestId;
                }
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    public int approveRenewalRequest(
            long requestId,
            String detailId,
            String decidedBy,
            int currentRenewalCount,
            int maximumRenewals,
            LocalDateTime newDueAt) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String lockRequestSql = "SELECT detail_id FROM renewal_request "
                        + "WHERE request_id = ? AND request_status = 'pending' FOR UPDATE";
                try (PreparedStatement statement = connection.prepareStatement(lockRequestSql)) {
                    statement.setLong(1, requestId);
                    try (ResultSet resultSet = statement.executeQuery()) {
                        if (!resultSet.next()
                                || !detailId.equals(resultSet.getString("detail_id"))) {
                            connection.rollback();
                            return 0;
                        }
                    }
                }

                String updateDetailSql = "UPDATE borrow_detail SET due_at = ?, "
                        + "renewal_count = renewal_count + 1 "
                        + "WHERE detail_id = ? AND renewal_count = ? "
                        + "AND renewal_count < ? AND returned_at IS NULL "
                        + "AND due_at IS NOT NULL AND EXISTS ("
                        + "SELECT 1 FROM borrow_slip WHERE slip_id = borrow_detail.slip_id "
                        + "AND slip_status = 'borrowed') "
                        + "AND EXISTS (SELECT 1 FROM renewal_request "
                        + "WHERE request_id = ? AND detail_id = ? "
                        + "AND request_status = 'pending')";
                int detailRows;
                try (PreparedStatement statement = connection.prepareStatement(updateDetailSql)) {
                    statement.setTimestamp(1, Timestamp.valueOf(newDueAt));
                    statement.setString(2, detailId);
                    statement.setInt(3, currentRenewalCount);
                    statement.setInt(4, maximumRenewals);
                    statement.setLong(5, requestId);
                    statement.setString(6, detailId);
                    detailRows = statement.executeUpdate();
                }
                if (detailRows == 0) {
                    connection.rollback();
                    return 0;
                }

                String updateRequestSql = "UPDATE renewal_request "
                        + "SET request_status = 'approved', decided_by = ?, "
                        + "decided_at = CURRENT_TIMESTAMP "
                        + "WHERE request_id = ? AND detail_id = ? "
                        + "AND request_status = 'pending'";
                int requestRows;
                try (PreparedStatement statement = connection.prepareStatement(updateRequestSql)) {
                    statement.setString(1, decidedBy);
                    statement.setLong(2, requestId);
                    statement.setString(3, detailId);
                    requestRows = statement.executeUpdate();
                }
                if (requestRows == 0) {
                    connection.rollback();
                    return 0;
                }

                connection.commit();
                return requestRows;
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    public int approveRenewalRequest(
            RenewalRequest request,
            String decidedBy,
            int currentRenewalCount,
            int maximumRenewals,
            LocalDateTime newDueAt) throws SQLException {
        int rows = approveRenewalRequest(
                request.getRequestId(),
                request.getDetailId(),
                decidedBy,
                currentRenewalCount,
                maximumRenewals,
                newDueAt);
        if (rows > 0) {
            request.setRequestStatus("approved");
            request.setDecidedBy(decidedBy);
            request.setDecidedAt(LocalDateTime.now());
        }
        return rows;
    }

    public int rejectRenewalRequest(
            long requestId, String decidedBy, String decisionNote) throws SQLException {
        String sql = "UPDATE renewal_request SET request_status = 'reject', "
                + "decision_note = ?, decided_by = ?, decided_at = CURRENT_TIMESTAMP "
                + "WHERE request_id = ? AND request_status = 'pending'";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, decisionNote);
            statement.setString(2, decidedBy);
            statement.setLong(3, requestId);
            return statement.executeUpdate();
        }
    }

    public int rejectRenewalRequest(
            RenewalRequest request, String decidedBy, String decisionNote) throws SQLException {
        int rows = rejectRenewalRequest(
                request.getRequestId(), decidedBy, decisionNote);
        if (rows > 0) {
            request.setRequestStatus("reject");
            request.setDecisionNote(decisionNote);
            request.setDecidedBy(decidedBy);
            request.setDecidedAt(LocalDateTime.now());
        }
        return rows;
    }

    private static String renewalRequestSelect() {
        return "SELECT r.request_id, r.detail_id, r.slip_id, r.copy_id, "
                + "r.reader_id, r.requested_by, r.extension_days, r.request_status, "
                + "r.decision_note, r.requested_at, r.decided_by, r.decided_at "
                + "FROM renewal_request r ";
    }

    private static RenewalRequest readRenewalRequest(ResultSet resultSet)
            throws SQLException {
        Timestamp requestedAt = resultSet.getTimestamp("requested_at");
        Timestamp decidedAt = resultSet.getTimestamp("decided_at");
        return new RenewalRequest(
                resultSet.getLong("request_id"),
                resultSet.getString("detail_id"),
                resultSet.getString("slip_id"),
                resultSet.getString("copy_id"),
                resultSet.getString("reader_id"),
                resultSet.getString("requested_by"),
                resultSet.getInt("extension_days"),
                resultSet.getString("request_status"),
                resultSet.getString("decision_note"),
                requestedAt == null ? null : requestedAt.toLocalDateTime(),
                resultSet.getString("decided_by"),
                decidedAt == null ? null : decidedAt.toLocalDateTime());
    }

    public String createSlip(
            String readerId,
            String bookId,
            String copyId,
            LocalDateTime borrowedAt,
            LocalDateTime dueAt) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String bookStatus;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT status FROM book WHERE book_id = ? FOR UPDATE")) {
                    statement.setString(1, bookId);
                    try (ResultSet resultSet = statement.executeQuery()) {
                        if (!resultSet.next()) {
                            throw new IllegalArgumentException(
                                    "Không tìm thấy tựa sách: " + bookId);
                        }
                        bookStatus = resultSet.getString("status");
                    }
                }
                if (!"active".equals(bookStatus)) {
                    throw new IllegalStateException("Tựa sách không hoạt động");
                }

                String reserveCopySql = "UPDATE book_copy SET copy_status = 'pending' "
                        + "WHERE copy_id = ? AND book_id = ? AND copy_status = 'available'";
                try (PreparedStatement statement = connection.prepareStatement(reserveCopySql)) {
                    statement.setString(1, copyId);
                    statement.setString(2, bookId);
                    if (statement.executeUpdate() == 0) {
                        throw new IllegalStateException(
                                "Bản sao đã được giữ hoặc không còn khả dụng: " + copyId);
                    }
                }

                String slipId = getNextId(connection, "borrow_slip", "slip_id", "S");
                BorrowSlip slip = new BorrowSlip(
                        slipId, readerId, null, borrowedAt, "pending", null);
                BorrowDetail detail = new BorrowDetail(
                        getNextId(connection, "borrow_detail", "detail_id", "D"),
                        slipId,
                        copyId,
                        dueAt,
                        null,
                        null,
                        null,
                        null);

                insertSlip(connection, slip);
                insertDetail(connection, detail);
                connection.commit();
                return slipId;
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    public int approveRequest(String slipId, String reviewerId) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String copyId = findCopyId(connection, slipId);
                if (copyId == null) {
                    connection.rollback();
                    return 0;
                }

                int slipRows;
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE borrow_slip SET slip_status = 'approved', review_by = ? "
                                + "WHERE slip_id = ? AND slip_status = 'pending'")) {
                    statement.setString(1, reviewerId);
                    statement.setString(2, slipId);
                    slipRows = statement.executeUpdate();
                }
                if (slipRows == 0) {
                    connection.rollback();
                    return 0;
                }

                int copyRows;
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE book_copy SET copy_status = 'reserved' "
                                + "WHERE copy_id = ? AND copy_status = 'pending'")) {
                    statement.setString(1, copyId);
                    copyRows = statement.executeUpdate();
                }
                if (copyRows == 0) {
                    connection.rollback();
                    return 0;
                }

                connection.commit();
                return slipRows;
            } catch (SQLException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    public int rejectRequest(String slipId, String reviewerId, String note) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String copyId = findCopyId(connection, slipId);
                if (copyId == null) {
                    throw new IllegalStateException(
                            "Phiếu mượn không có chi tiết bản sao: " + slipId);
                }

                int slipRows;
                String rejectSql = "UPDATE borrow_slip "
                        + "SET slip_status = 'reject', review_by = ?, note = ? "
                        + "WHERE slip_id = ? AND slip_status = 'pending'";
                try (PreparedStatement statement = connection.prepareStatement(rejectSql)) {
                    statement.setString(1, reviewerId);
                    statement.setString(2, note);
                    statement.setString(3, slipId);
                    slipRows = statement.executeUpdate();
                }
                if (slipRows == 0) {
                    connection.rollback();
                    return 0;
                }

                int copyRows;
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE book_copy SET copy_status = 'available' "
                                + "WHERE copy_id = ? AND copy_status = 'pending'")) {
                    statement.setString(1, copyId);
                    copyRows = statement.executeUpdate();
                }
                if (copyRows == 0) {
                    String copyStatus = findCopyStatus(connection, copyId);
                    if (!"available".equals(copyStatus)) {
                        throw new IllegalStateException(
                                "Không thể từ chối phiếu mượn vì bản sao "
                                        + copyId + " đang ở trạng thái "
                                        + (copyStatus == null ? "không tồn tại" : copyStatus));
                    }
                }

                connection.commit();
                return slipRows;
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    public int confirmDelivery(String slipId) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String copyId = findCopyId(connection, slipId);
                if (copyId == null) {
                    connection.rollback();
                    return 0;
                }

                int copyRows;
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE book_copy SET copy_status = 'borrowed' "
                                + "WHERE copy_id = ? AND copy_status = 'reserved'")) {
                    statement.setString(1, copyId);
                    copyRows = statement.executeUpdate();
                }
                if (copyRows == 0) {
                    connection.rollback();
                    return 0;
                }

                int slipRows;
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE borrow_slip SET slip_status = 'borrowed' "
                                + "WHERE slip_id = ? AND slip_status = 'approved' "
                                + "AND borrowed_at IS NOT NULL "
                                + "AND EXISTS (SELECT 1 FROM borrow_detail "
                                + "WHERE slip_id = ? AND due_at IS NOT NULL "
                                + "AND returned_at IS NULL)")) {
                    statement.setString(1, slipId);
                    statement.setString(2, slipId);
                    slipRows = statement.executeUpdate();
                }
                if (slipRows == 0) {
                    connection.rollback();
                    return 0;
                }

                connection.commit();
                return slipRows;
            } catch (SQLException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    public int processOverdueBorrowSlips(LocalDate today) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String markOverdueSql = "UPDATE borrow_slip s "
                        + "JOIN borrow_detail d ON d.slip_id = s.slip_id "
                        + "SET s.slip_status = 'overdue' "
                        + "WHERE s.slip_status = 'borrowed' AND d.returned_at IS NULL "
                        + "AND d.due_at IS NOT NULL AND DATE(d.due_at) < ?";
                try (PreparedStatement statement = connection.prepareStatement(markOverdueSql)) {
                    statement.setDate(1, java.sql.Date.valueOf(today));
                    statement.executeUpdate();
                }

                String selectNeverReturnedSql = "SELECT s.slip_id, s.reader_id, u.username, "
                        + "b.title, d.copy_id, DATEDIFF(?, DATE(d.due_at)) AS days_overdue "
                        + "FROM borrow_slip s "
                        + "JOIN borrow_detail d ON d.slip_id = s.slip_id "
                        + "JOIN `user` u ON u.user_id = s.reader_id "
                        + "JOIN book_copy bc ON bc.copy_id = d.copy_id "
                        + "JOIN book b ON b.book_id = bc.book_id "
                        + "WHERE s.slip_status = 'overdue' AND d.returned_at IS NULL "
                        + "AND d.due_at IS NOT NULL AND DATE(d.due_at) <= ? "
                        + "FOR UPDATE";
                List<NeverReturnedLoan> loans = new ArrayList<>();
                try (PreparedStatement statement =
                             connection.prepareStatement(selectNeverReturnedSql)) {
                    statement.setDate(1, java.sql.Date.valueOf(today));
                    statement.setDate(2, java.sql.Date.valueOf(today.minusDays(7)));
                    try (ResultSet resultSet = statement.executeQuery()) {
                        while (resultSet.next()) {
                            loans.add(new NeverReturnedLoan(
                                    resultSet.getString("slip_id"),
                                    resultSet.getString("reader_id"),
                                    resultSet.getString("username"),
                                    resultSet.getString("title"),
                                    resultSet.getString("copy_id"),
                                    resultSet.getInt("days_overdue")));
                        }
                    }
                }

                int changed = 0;
                for (NeverReturnedLoan loan : loans) {
                    String updateSlipSql = "UPDATE borrow_slip SET slip_status = 'never_returned' "
                            + "WHERE slip_id = ? AND slip_status = 'overdue'";
                    try (PreparedStatement statement = connection.prepareStatement(updateSlipSql)) {
                        statement.setString(1, loan.slipId);
                        if (statement.executeUpdate() == 0) {
                            continue;
                        }
                    }

                    try (PreparedStatement statement = connection.prepareStatement(
                            "UPDATE book_copy SET copy_status = 'retired' "
                                    + "WHERE copy_id = ?")) {
                        statement.setString(1, loan.copyId);
                        statement.executeUpdate();
                    }
                    try (PreparedStatement statement = connection.prepareStatement(
                            "INSERT IGNORE INTO overdue_reader_restriction "
                                    + "(reader_id, previous_status) "
                                    + "SELECT user_id, status FROM `user` WHERE user_id = ?")) {
                        statement.setString(1, loan.readerId);
                        statement.executeUpdate();
                    }
                    try (PreparedStatement statement = connection.prepareStatement(
                            "UPDATE `user` SET status = 'restricted' "
                                    + "WHERE user_id = ? AND status = 'active'")) {
                        statement.setString(1, loan.readerId);
                        statement.executeUpdate();
                    }

                    String readerMessage = String.format(
                            "Phiếu %s của tựa sách \"%s\" đã quá hạn %d ngày và được ghi nhận "
                                    + "là chưa trả. Tài khoản của bạn bị hạn chế; vui lòng trả "
                                    + "sách và liên hệ thủ thư để mở khóa.",
                            loan.slipId, loan.bookTitle, loan.daysOverdue);
                    UserNotificationRepository.insertForUser(
                            connection, loan.readerId, readerMessage);
                    UserNotificationRepository.insertForActiveLibrarians(
                            connection,
                            String.format(
                                    "Độc giả %s chưa trả tựa sách \"%s\" (phiếu %s) sau %d ngày "
                                            + "quá hạn; hệ thống đã hạn chế tài khoản.",
                                    loan.username, loan.bookTitle, loan.slipId, loan.daysOverdue));
                    changed++;
                }
                String enforceRestrictionSql = "UPDATE `user` u "
                        + "JOIN overdue_reader_restriction r ON r.reader_id = u.user_id "
                        + "SET u.status = 'restricted' WHERE u.status = 'active' "
                        + "AND EXISTS (SELECT 1 FROM borrow_slip s "
                        + "WHERE s.reader_id = u.user_id AND s.slip_status = 'never_returned')";
                try (PreparedStatement statement =
                             connection.prepareStatement(enforceRestrictionSql)) {
                    statement.executeUpdate();
                }
                connection.commit();
                return changed;
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    public int returnCopy(
            String detailId,
            String slipId,
            String copyId,
            String readerId,
            String bookTitle,
            String confirmedById,
            String condition,
            String copyStatus,
            String note,
            LocalDateTime returnedAt,
            long daysOverdue) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int affected;
                String updateDetailSql = "UPDATE borrow_detail SET returned_at = ?, "
                        + "return_condition = ?, return_confirmed_by = ?, note = ? "
                        + "WHERE detail_id = ? AND returned_at IS NULL AND due_at IS NOT NULL "
                        + "AND EXISTS (SELECT 1 FROM borrow_slip "
                        + "WHERE slip_id = ? "
                        + "AND slip_status IN ('borrowed', 'overdue', 'never_returned'))";
                try (PreparedStatement statement = connection.prepareStatement(updateDetailSql)) {
                    statement.setTimestamp(1, Timestamp.valueOf(returnedAt));
                    statement.setString(2, condition);
                    statement.setString(3, confirmedById);
                    statement.setString(4, note);
                    statement.setString(5, detailId);
                    statement.setString(6, slipId);
                    affected = statement.executeUpdate();
                }

                if (affected == 0) {
                    connection.rollback();
                    return 0;
                }

                String updateSlipSql = "UPDATE borrow_slip SET slip_status = 'returned' "
                        + "WHERE slip_id = ? "
                        + "AND slip_status IN ('borrowed', 'overdue', 'never_returned') "
                        + "AND NOT EXISTS ("
                        + "SELECT 1 FROM borrow_detail WHERE slip_id = ? AND returned_at IS NULL)";
                try (PreparedStatement statement = connection.prepareStatement(updateSlipSql)) {
                    statement.setString(1, slipId);
                    statement.setString(2, slipId);
                    if (statement.executeUpdate() == 0) {
                        connection.rollback();
                        return 0;
                    }
                    affected++;
                }

                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT copy_id FROM book_copy WHERE copy_id = ? FOR UPDATE")) {
                    statement.setString(1, copyId);
                    try (ResultSet resultSet = statement.executeQuery()) {
                        if (!resultSet.next()) {
                            throw new SQLException("Không tìm thấy bản sao: " + copyId);
                        }
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE book_copy SET copy_status = ? "
                                + "WHERE copy_id = ?")) {
                    statement.setString(1, copyStatus);
                    statement.setString(2, copyId);
                    statement.executeUpdate();
                }
                affected++;

                String previousReaderStatus;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT status FROM `user` WHERE user_id = ?")) {
                    statement.setString(1, readerId);
                    try (ResultSet resultSet = statement.executeQuery()) {
                        if (!resultSet.next()) {
                            throw new SQLException("Không tìm thấy độc giả: " + readerId);
                        }
                        previousReaderStatus = resultSet.getString("status");
                    }
                }
                String unlockReaderSql = "UPDATE `user` SET status = ("
                        + "SELECT previous_status FROM overdue_reader_restriction "
                        + "WHERE reader_id = ?) "
                        + "WHERE user_id = ? AND status = 'restricted' "
                        + "AND EXISTS (SELECT 1 FROM overdue_reader_restriction "
                        + "WHERE reader_id = ?) "
                        + "AND NOT EXISTS (SELECT 1 FROM borrow_slip "
                        + "WHERE reader_id = ? AND slip_status = 'never_returned')";
                try (PreparedStatement statement = connection.prepareStatement(unlockReaderSql)) {
                    statement.setString(1, readerId);
                    statement.setString(2, readerId);
                    statement.setString(3, readerId);
                    statement.setString(4, readerId);
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM overdue_reader_restriction WHERE reader_id = ? "
                                + "AND NOT EXISTS (SELECT 1 FROM borrow_slip "
                                + "WHERE reader_id = ? AND slip_status = 'never_returned')")) {
                    statement.setString(1, readerId);
                    statement.setString(2, readerId);
                    statement.executeUpdate();
                }
                String readerStatus;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT status FROM `user` WHERE user_id = ?")) {
                    statement.setString(1, readerId);
                    try (ResultSet resultSet = statement.executeQuery()) {
                        if (!resultSet.next()) {
                            throw new SQLException("Không tìm thấy độc giả: " + readerId);
                        }
                        readerStatus = resultSet.getString("status");
                    }
                }

                boolean hasNeverReturnedBooks;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT 1 FROM borrow_slip WHERE reader_id = ? "
                                + "AND slip_status = 'never_returned' LIMIT 1")) {
                    statement.setString(1, readerId);
                    try (ResultSet resultSet = statement.executeQuery()) {
                        hasNeverReturnedBooks = resultSet.next();
                    }
                }

                String readerMessage = "Thủ thư đã xác nhận trả tựa sách \"" + bookTitle
                        + "\" cho phiếu " + slipId + ".";
                if ("restricted".equals(previousReaderStatus)
                        && "active".equals(readerStatus)) {
                    readerMessage += " Tài khoản của bạn đã được mở khóa.";
                } else if ("restricted".equals(readerStatus) && hasNeverReturnedBooks) {
                    readerMessage += " Tài khoản vẫn bị hạn chế do còn sách chưa trả.";
                } else if ("restricted".equals(readerStatus)) {
                    readerMessage += " Tài khoản vẫn bị hạn chế; vui lòng liên hệ quản lý.";
                }
                UserNotificationRepository.insertForUser(
                        connection, readerId, readerMessage);
                UserNotificationRepository.insertForActiveLibrarians(
                        connection,
                        String.format(
                                "Đã xác nhận trả tựa sách \"%s\" cho độc giả %s (phiếu %s); "
                                        + "quá hạn %d ngày.",
                                bookTitle, readerId, slipId, daysOverdue));
                connection.commit();
                return affected;
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    private static String getNextId(
            Connection connection, String table, String idColumn, String prefix)
            throws SQLException {
        String sql = "SELECT " + idColumn + " FROM " + table
                + " WHERE " + idColumn + " REGEXP ?";
        int maxSequence = 0;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "^" + prefix + "[0-9]+$");
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String id = resultSet.getString(idColumn);
                    maxSequence = Math.max(
                            maxSequence, Integer.parseInt(id.substring(prefix.length())));
                }
            }
        }
        return String.format(Locale.ROOT, prefix + "%03d", maxSequence + 1);
    }

    private static String findCopyId(Connection connection, String slipId) throws SQLException {
        String sql = "SELECT copy_id FROM borrow_detail WHERE slip_id = ? "
                + "ORDER BY detail_id LIMIT 1 FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, slipId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getString("copy_id") : null;
            }
        }
    }

    private static String findCopyStatus(Connection connection, String copyId)
            throws SQLException {
        try (PreparedStatement statement =
                connection.prepareStatement("SELECT copy_status FROM book_copy WHERE copy_id = ?")) {
            statement.setString(1, copyId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getString("copy_status") : null;
            }
        }
    }

    private static void insertSlip(Connection connection, BorrowSlip slip) throws SQLException {
        String sql = "INSERT INTO borrow_slip "
                + "(slip_id, reader_id, review_by, borrowed_at, slip_status, note) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, slip.getSlipId());
            statement.setString(2, slip.getReaderId());
            statement.setString(3, slip.getReviewBy());
            if (slip.getBorrowedAt() == null) {
                statement.setNull(4, java.sql.Types.TIMESTAMP);
            } else {
                statement.setObject(4, slip.getBorrowedAt());
            }
            statement.setString(5, slip.getSlipStatus());
            statement.setString(6, slip.getNote());
            statement.executeUpdate();
        }
    }

    private static void insertDetail(Connection connection, BorrowDetail detail)
            throws SQLException {
        String sql = "INSERT INTO borrow_detail (detail_id, slip_id, copy_id, due_at, note) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, detail.getDetailId());
            statement.setString(2, detail.getSlipId());
            statement.setString(3, detail.getCopyId());
            if (detail.getDueAt() == null) {
                statement.setNull(4, java.sql.Types.TIMESTAMP);
            } else {
                statement.setTimestamp(4, Timestamp.valueOf(detail.getDueAt()));
            }
            statement.setString(5, detail.getNote());
            statement.executeUpdate();
        }
    }

    public static final class CopyAvailability {
        private final String bookStatus;
        private final String copyStatus;
        private final int availableCopies;
        private final String availableCopyId;

        public CopyAvailability(
                String bookStatus,
                String copyStatus,
                int availableCopies,
                String availableCopyId) {
            this.bookStatus = bookStatus;
            this.copyStatus = copyStatus;
            this.availableCopies = availableCopies;
            this.availableCopyId = availableCopyId;
        }

        public String getBookStatus() {
            return bookStatus;
        }

        public String getCopyStatus() {
            return copyStatus;
        }

        public int getAvailableCopies() {
            return availableCopies;
        }

        public String getAvailableCopyId() {
            return availableCopyId;
        }
    }

    public static final class BookAvailability {
        private final String bookStatus;
        private final int availableCopies;
        private final String availableCopyId;

        public BookAvailability(String bookStatus, int availableCopies, String availableCopyId) {
            this.bookStatus = bookStatus;
            this.availableCopies = availableCopies;
            this.availableCopyId = availableCopyId;
        }

        public String getBookStatus() {
            return bookStatus;
        }

        public int getAvailableCopies() {
            return availableCopies;
        }

        public String getAvailableCopyId() {
            return availableCopyId;
        }
    }

    private static final class NeverReturnedLoan {
        private final String slipId;
        private final String readerId;
        private final String username;
        private final String bookTitle;
        private final String copyId;
        private final int daysOverdue;

        private NeverReturnedLoan(
                String slipId,
                String readerId,
                String username,
                String bookTitle,
                String copyId,
                int daysOverdue) {
            this.slipId = slipId;
            this.readerId = readerId;
            this.username = username;
            this.bookTitle = bookTitle;
            this.copyId = copyId;
            this.daysOverdue = daysOverdue;
        }
    }

    private static void rollback(Connection connection, Exception exception) {
        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            exception.addSuppressed(rollbackException);
        }
    }

}