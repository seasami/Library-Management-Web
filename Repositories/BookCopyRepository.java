package Repositories;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import Models.BookCopy;

public class BookCopyRepository {
    public List<BookCopy> all() throws SQLException {
        String sql = "SELECT copy_id, book_id, copy_code, copy_status, created_at "
                + "FROM book_copy ORDER BY copy_id";
        List<BookCopy> bookCopies = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                bookCopies.add(mapBookCopy(resultSet));
            }
        }
        return bookCopies;
    }

    public int getNextCopyIdSequence() throws SQLException {
        String sql = "SELECT copy_id FROM book_copy "
                + "WHERE copy_id REGEXP '^CP[0-9]{3}$'";
        int maxSequence = 0;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                String copyId = resultSet.getString("copy_id");
                maxSequence = Math.max(maxSequence, Integer.parseInt(copyId.substring(2)));
            }
        }
        return maxSequence + 1;
    }

    public int getNextCopyCodeSequence(String bookId) throws SQLException {
        String sql = "SELECT copy_code FROM book_copy WHERE book_id = ?";
        String prefix = "LIB-" + bookId + "-";
        int maxSequence = 0;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, bookId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String copyCode = resultSet.getString("copy_code");
                    if (copyCode.startsWith(prefix)) {
                        String sequence = copyCode.substring(prefix.length());
                        if (sequence.matches("[0-9]{3}")) {
                            maxSequence = Math.max(maxSequence, Integer.parseInt(sequence));
                        }
                    }
                }
            }
        }
        return maxSequence + 1;
    }

    public int countNonRetiredByBookId(String bookId) throws SQLException {
        return countByBookId(bookId, "copy_status <> 'retired'");
    }

    public int countBorrowedByBookId(String bookId) throws SQLException {
        String sql = "SELECT COUNT(DISTINCT bc.copy_id) FROM book_copy bc "
                + "JOIN borrow_detail d ON d.copy_id = bc.copy_id "
                + "JOIN borrow_slip s ON s.slip_id = d.slip_id "
                + "WHERE bc.book_id = ? AND s.slip_status = 'borrowed' "
                + "AND d.returned_at IS NULL";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, bookId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    public int countRetirableByBookId(String bookId) throws SQLException {
        return countByBookId(
                bookId, "copy_status IN ('available', 'maintenance')");
    }

    private int countByBookId(String bookId, String condition) throws SQLException {
        String sql = "SELECT COUNT(*) FROM book_copy WHERE book_id = ? AND " + condition;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, bookId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    public void retireCopies(String bookId, int quantity) throws SQLException {
        if (quantity == 0) {
            return;
        }

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                List<String> copyIds = new ArrayList<>();
                String selectSql = "SELECT copy_id FROM book_copy "
                        + "WHERE book_id = ? AND copy_status IN ('available', 'maintenance') "
                        + "ORDER BY copy_id LIMIT ? FOR UPDATE";
                try (PreparedStatement statement = connection.prepareStatement(selectSql)) {
                    statement.setString(1, bookId);
                    statement.setInt(2, quantity);
                    try (ResultSet resultSet = statement.executeQuery()) {
                        while (resultSet.next()) {
                            copyIds.add(resultSet.getString("copy_id"));
                        }
                    }
                }
                if (copyIds.size() != quantity) {
                    throw new IllegalStateException(
                            "Không thể giảm số lượng vì một số bản sao đang được mượn "
                                    + "hoặc có yêu cầu giữ chỗ");
                }

                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE book_copy SET copy_status = 'retired' "
                                + "WHERE copy_id = ? "
                                + "AND copy_status IN ('available', 'maintenance')")) {
                    for (String copyId : copyIds) {
                        statement.setString(1, copyId);
                        statement.addBatch();
                    }
                    int[] updated = statement.executeBatch();
                    for (int result : updated) {
                        if (result != 1 && result != PreparedStatement.SUCCESS_NO_INFO) {
                            throw new IllegalStateException(
                                    "Không thể cập nhật trạng thái bản sao: " + result);
                        }
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }
                throw exception;
            }
        }
    }

    public Optional<BookCopy> findById(String copyId) throws SQLException {
        String sql = "SELECT copy_id, book_id, copy_code, copy_status, created_at FROM book_copy WHERE copy_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, copyId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(mapBookCopy(resultSet))
                        : Optional.empty();
            }
        }
    }

    public String insert(BookCopy bookCopy) throws SQLException {
        String sql = "INSERT INTO book_copy (copy_id, book_id, copy_code, copy_status) VALUES (?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindBookCopy(statement, bookCopy);
            statement.executeUpdate();
            setGeneratedTimestamp(connection, bookCopy);
            return bookCopy.getCopyId();
        }
    }

    public int update(BookCopy bookCopy) throws SQLException {
        String sql = "UPDATE book_copy SET book_id = ?, copy_code = ?, copy_status = ? "
                + "WHERE copy_id = ?";

        try (Connection connection = DatabaseConnection.getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, bookCopy.getBookId());
                statement.setString(2, bookCopy.getCopyCode());
                statement.setString(3, bookCopy.getCopyStatus());
                statement.setString(4, bookCopy.getCopyId());
                int affected = statement.executeUpdate();
                setGeneratedTimestamp(connection, bookCopy);
                return affected;
            }
        }
    }

    public int deleteById(String copyId) throws SQLException {
        String sql = "DELETE FROM book_copy WHERE copy_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, copyId);
            return statement.executeUpdate();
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

    private static void bindBookCopy(PreparedStatement statement, BookCopy bookCopy)
            throws SQLException {
        statement.setString(1, bookCopy.getCopyId());
        statement.setString(2, bookCopy.getBookId());
        statement.setString(3, bookCopy.getCopyCode());
        statement.setString(4, bookCopy.getCopyStatus());
    }

    private static BookCopy mapBookCopy(ResultSet resultSet) throws SQLException {
        Timestamp createdAt = resultSet.getTimestamp("created_at");
        return new BookCopy(
                resultSet.getString("copy_id"),
                resultSet.getString("book_id"),
                resultSet.getString("copy_code"),
                resultSet.getString("copy_status"),
                createdAt == null ? null : createdAt.toLocalDateTime());
    }

    private static void setGeneratedTimestamp(Connection connection, BookCopy bookCopy)
            throws SQLException {
        String sql = "SELECT created_at FROM book_copy WHERE copy_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, bookCopy.getCopyId());
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    Timestamp createdAt = resultSet.getTimestamp("created_at");
                    if (createdAt != null) {
                        bookCopy.setCreatedAt(createdAt.toLocalDateTime());
                    }
                }
            }
        }
    }

}