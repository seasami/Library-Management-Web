package Repositories;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.OptionalInt;

import Models.BorrowDetail;
import Models.BorrowSlip;

public class BorrowRepository {
    public List<BorrowSlip> all() throws SQLException {
        String sql = "SELECT slip_id, reader_id, created_by, borrowed_at, slip_status, note "
                + "FROM borrow_slips ORDER BY slip_id";
        List<BorrowSlip> borrowSlips = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                BorrowSlip borrowSlip = new BorrowSlip();
                borrowSlip.setSlipId(resultSet.getString("slip_id"));
                borrowSlip.setReaderId(resultSet.getString("reader_id"));
                borrowSlip.setCreatedBy(resultSet.getString("created_by"));
                Timestamp borrowedAt = resultSet.getTimestamp("borrowed_at");
                if (borrowedAt != null) {
                    borrowSlip.setBorrowedAt(borrowedAt.toLocalDateTime());
                }
                borrowSlip.setSlipStatus(resultSet.getString("slip_status"));
                borrowSlip.setNote(resultSet.getString("note"));
                borrowSlips.add(borrowSlip);
            }
        }
        return borrowSlips;
    }

    public String getNextSlipId() throws SQLException {
        return getNextId("borrow_slips", "slip_id", "S");
    }

    public String getNextDetailId() throws SQLException {
        return getNextId("borrow_details", "detail_id", "D");
    }

    public OptionalInt findMinimumAgeForCopy(String copyId) throws SQLException {
        String sql = "SELECT b.min_reader_age FROM book_copies bc "
                + "JOIN books b ON b.book_id = bc.book_id WHERE bc.copy_id = ?";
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

    public boolean hasActiveSubscription(String readerId, LocalDateTime at)
            throws SQLException {
        String sql = "SELECT 1 FROM reader_subscriptions WHERE reader_id = ? "
                + "AND subscription_status = 'active' AND started_at <= ? "
                + "AND expires_at > ? LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            Timestamp timestamp = Timestamp.valueOf(at);
            statement.setString(1, readerId);
            statement.setTimestamp(2, timestamp);
            statement.setTimestamp(3, timestamp);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public void createLoan(
            BorrowSlip slip, BorrowDetail detail, int maximumBooks) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                requireActiveReader(connection, slip.getReaderId());
                if (countActiveLoans(connection, slip.getReaderId()) >= maximumBooks) {
                    throw new IllegalStateException("Độc giả đã đạt giới hạn số sách được mượn");
                }
                requireAvailableCopy(connection, detail.getCopyId());
                if (hasUnreturnedDetail(connection, detail.getCopyId())) {
                    throw new IllegalStateException("Bản sao này đang được mượn");
                }
                insertSlip(connection, slip);
                insertDetail(connection, detail);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    public void returnCopy(
            String copyId,
            String readerId,
            String confirmedById,
            String condition,
            String note,
            LocalDateTime returnedAt) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                lockCopy(connection, copyId);
                ActiveDetail detail = findActiveDetail(connection, copyId, readerId)
                        .orElseThrow(() -> new IllegalStateException(
                                "Sách không tồn tại trong phiếu mượn hoặc đã được trả."));

                String updateDetailSql = "UPDATE borrow_details SET returned_at = ?, "
                        + "return_condition = ?, return_confirmed_by = ?, note = ? "
                        + "WHERE detail_id = ? AND returned_at IS NULL";
                try (PreparedStatement statement = connection.prepareStatement(updateDetailSql)) {
                    statement.setTimestamp(1, Timestamp.valueOf(returnedAt));
                    statement.setString(2, condition);
                    statement.setString(3, confirmedById);
                    statement.setString(4, note);
                    statement.setString(5, detail.detailId());
                    if (statement.executeUpdate() != 1) {
                        throw new IllegalStateException("Sách đã được trả.");
                    }
                }

                String updateSlipSql = "UPDATE borrow_slips SET slip_status = 'completed' "
                        + "WHERE slip_id = ? AND NOT EXISTS ("
                        + "SELECT 1 FROM borrow_details WHERE slip_id = ? AND returned_at IS NULL)";
                try (PreparedStatement statement = connection.prepareStatement(updateSlipSql)) {
                    statement.setString(1, detail.slipId());
                    statement.setString(2, detail.slipId());
                    statement.executeUpdate();
                }

                String copyStatus = copyStatusForCondition(condition);
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE book_copies SET copy_status = ? WHERE copy_id = ?")) {
                    statement.setString(1, copyStatus);
                    statement.setString(2, copyId);
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    private static String getNextId(String table, String idColumn, String prefix)
            throws SQLException {
        String sql = "SELECT " + idColumn + " FROM " + table
                + " WHERE " + idColumn + " REGEXP ?";
        int maxSequence = 0;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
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

    private static void requireActiveReader(Connection connection, String readerId)
            throws SQLException {
        String sql = "SELECT u.status FROM users u JOIN readers r ON r.user_id = u.user_id "
                + "WHERE r.user_id = ? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, readerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new IllegalArgumentException("Không tìm thấy độc giả: " + readerId);
                }
                if (!"active".equals(resultSet.getString("status"))) {
                    throw new IllegalStateException("Tài khoản độc giả không hoạt động");
                }
            }
        }
    }

    private static int countActiveLoans(Connection connection, String readerId)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM borrow_details d "
                + "JOIN borrow_slips s ON s.slip_id = d.slip_id "
                + "WHERE s.reader_id = ? AND s.slip_status = 'open' "
                + "AND d.returned_at IS NULL";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, readerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    private static void requireAvailableCopy(Connection connection, String copyId)
            throws SQLException {
        String sql = "SELECT bc.copy_status, b.status FROM book_copies bc "
                + "JOIN books b ON b.book_id = bc.book_id "
                + "WHERE bc.copy_id = ? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, copyId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new IllegalArgumentException("Không tìm thấy bản sao: " + copyId);
                }
                if (!"available".equals(resultSet.getString("copy_status"))) {
                    throw new IllegalStateException("Bản sao không ở trạng thái sẵn sàng");
                }
                if (!"active".equals(resultSet.getString("status"))) {
                    throw new IllegalStateException("Tựa sách không hoạt động");
                }
            }
        }
    }

    private static boolean hasUnreturnedDetail(Connection connection, String copyId)
            throws SQLException {
        String sql = "SELECT detail_id FROM borrow_details "
                + "WHERE copy_id = ? AND returned_at IS NULL LIMIT 1 FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, copyId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    private static void insertSlip(Connection connection, BorrowSlip slip) throws SQLException {
        String sql = "INSERT INTO borrow_slips "
                + "(slip_id, reader_id, created_by, borrowed_at, slip_status, note) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, slip.getSlipId());
            statement.setString(2, slip.getReaderId());
            statement.setString(3, slip.getCreatedBy());
            statement.setTimestamp(4, Timestamp.valueOf(slip.getBorrowedAt()));
            statement.setString(5, slip.getSlipStatus());
            statement.setString(6, slip.getNote());
            statement.executeUpdate();
        }
    }

    private static void insertDetail(Connection connection, BorrowDetail detail)
            throws SQLException {
        String sql = "INSERT INTO borrow_details (detail_id, slip_id, copy_id, due_at, note) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, detail.getDetailId());
            statement.setString(2, detail.getSlipId());
            statement.setString(3, detail.getCopyId());
            statement.setTimestamp(4, Timestamp.valueOf(detail.getDueAt()));
            statement.setString(5, detail.getNote());
            statement.executeUpdate();
        }
    }

    private static void lockCopy(Connection connection, String copyId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT copy_id FROM book_copies WHERE copy_id = ? FOR UPDATE")) {
            statement.setString(1, copyId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new IllegalArgumentException("Không tìm thấy bản sao: " + copyId);
                }
            }
        }
    }

    private static java.util.Optional<ActiveDetail> findActiveDetail(
            Connection connection, String copyId, String readerId) throws SQLException {
        String sql = "SELECT d.detail_id, d.slip_id FROM borrow_details d "
                + "JOIN borrow_slips s ON s.slip_id = d.slip_id "
                + "WHERE d.copy_id = ? AND s.reader_id = ? AND d.returned_at IS NULL "
                + "ORDER BY d.due_at LIMIT 1 FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, copyId);
            statement.setString(2, readerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? java.util.Optional.of(new ActiveDetail(
                                resultSet.getString("detail_id"),
                                resultSet.getString("slip_id")))
                        : java.util.Optional.empty();
            }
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

    private static void rollback(Connection connection, Exception exception) {
        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            exception.addSuppressed(rollbackException);
        }
    }

    private static final class ActiveDetail {
        private final String detailId;
        private final String slipId;

        private ActiveDetail(String detailId, String slipId) {
            this.detailId = detailId;
            this.slipId = slipId;
        }

        private String detailId() {
            return detailId;
        }

        private String slipId() {
            return slipId;
        }
    }
}
