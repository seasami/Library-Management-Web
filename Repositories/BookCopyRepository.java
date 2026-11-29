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
                + "FROM book_copies ORDER BY copy_id";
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
        String sql = "SELECT copy_id FROM book_copies "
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
        String sql = "SELECT copy_code FROM book_copies WHERE book_id = ?";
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

    public Optional<BookCopy> findById(String copyId) throws SQLException {
        String sql = "SELECT copy_id, book_id, copy_code, copy_status, created_at FROM book_copies WHERE copy_id = ?";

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

    public void insert(BookCopy bookCopy) throws SQLException {
        String sql = "INSERT INTO book_copies (copy_id, book_id, copy_code, copy_status) VALUES (?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindBookCopy(statement, bookCopy);
            statement.executeUpdate();
            setGeneratedTimestamp(connection, bookCopy);
        }
    }

    public void update(BookCopy bookCopy) throws SQLException {
        String sql = "UPDATE book_copies SET book_id = ?, copy_code = ?, copy_status = ? "
                + "WHERE copy_id = ?";

        try (Connection connection = DatabaseConnection.getConnection()) {
            if (!exists(connection, bookCopy.getCopyId())) {
                throw new SQLException("Copy ID không tồn tại: " + bookCopy.getCopyId());
            }
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, bookCopy.getBookId());
                statement.setString(2, bookCopy.getCopyCode());
                statement.setString(3, bookCopy.getCopyStatus());
                statement.setString(4, bookCopy.getCopyId());
                statement.executeUpdate();
                setGeneratedTimestamp(connection, bookCopy);
            }
        }
    }

    public void deleteById(String copyId) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            if (!exists(connection, copyId)) {
                throw new SQLException("Copy ID không tồn tại: " + copyId);
            }
        }
        String sql = "DELETE FROM book_copies WHERE copy_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, copyId);
            statement.executeUpdate();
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
        BookCopy bookCopy = new BookCopy();
        bookCopy.setCopyId(resultSet.getString("copy_id"));
        bookCopy.setBookId(resultSet.getString("book_id"));
        bookCopy.setCopyCode(resultSet.getString("copy_code"));
        bookCopy.setCopyStatus(resultSet.getString("copy_status"));
        Timestamp createdAt = resultSet.getTimestamp("created_at");
        if (createdAt != null) {
            bookCopy.setCreatedAt(createdAt.toLocalDateTime());
        }
        return bookCopy;
    }

    private static void setGeneratedTimestamp(Connection connection, BookCopy bookCopy)
            throws SQLException {
        String sql = "SELECT created_at FROM book_copies WHERE copy_id = ?";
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

    private static boolean exists(Connection connection, String copyId) throws SQLException {
        try (PreparedStatement statement =
                     connection.prepareStatement("SELECT 1 FROM book_copies WHERE copy_id = ?")) {
            statement.setString(1, copyId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }
}