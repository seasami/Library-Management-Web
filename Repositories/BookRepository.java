package Repositories;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import Models.Book;

public class BookRepository {
    public List<Book> all() throws SQLException {
        String sql = "SELECT book_id, title, category_id, secondary_category_id, "
                + "publisher_id, publication_year, min_reader_age, status, description, "
                + "created_at, updated_at FROM books ORDER BY book_id";
        List<Book> books = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                books.add(mapBook(resultSet));
            }
        }
        return books;
    }

    public Optional<Book> findByTitle(String title) throws SQLException {
        String sql = "SELECT book_id, title, category_id, secondary_category_id, "
                + "publisher_id, publication_year, min_reader_age, status, description, "
                + "created_at, updated_at FROM books WHERE title = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, title);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(mapBook(resultSet))
                        : Optional.empty();
            }
        }
    }

    public Optional<Book> findById(String bookId) throws SQLException {
        String sql = "SELECT book_id, title, category_id, secondary_category_id, "
                + "publisher_id, publication_year, "
                + "min_reader_age, status, description, created_at, updated_at "
                + "FROM books WHERE book_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, bookId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(mapBook(resultSet))
                        : Optional.empty();
            }
        }
    }

    public void insert(Book book) throws SQLException {
        String sql = "INSERT INTO books (book_id, title, category_id, secondary_category_id, "
                + "publisher_id, "
                + "publication_year, min_reader_age, status, description) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindBook(statement, book);
            statement.executeUpdate();
            setGeneratedTimestamps(connection, book);
        }
    }

    public void update(Book book) throws SQLException {
        String sql = "UPDATE books SET title = ?, category_id = ?, "
                + "secondary_category_id = ?, publisher_id = ?, publication_year = ?, "
                + "min_reader_age = ?, status = ?, description = ? "
                + "WHERE book_id = ?";

        try (Connection connection = DatabaseConnection.getConnection()) {
            if (!exists(connection, book.getBookId())) {
                throw new SQLException("Book ID không tồn tại: " + book.getBookId());
            }
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, book.getTitle());
                statement.setString(2, book.getCategoryId());
                statement.setString(3, book.getSecondaryCategoryId());
                statement.setString(4, book.getPublisherId());
                setInteger(statement, 5, book.getPublicationYear());
                statement.setInt(6, book.getMinReaderAge() == null ? 0 : book.getMinReaderAge());
                statement.setString(7, book.getStatus());
                statement.setString(8, book.getDescription());
                statement.setString(9, book.getBookId());
                statement.executeUpdate();
                setGeneratedTimestamps(connection, book);
            }
        }
    }

    public void deleteById(String bookId) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            if (!exists(connection, bookId)) {
                throw new SQLException("Book ID không tồn tại: " + bookId);
            }
        }
        String sql = "DELETE FROM books WHERE book_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, bookId);
            statement.executeUpdate();
        }
    }

    private static void bindBook(PreparedStatement statement, Book book) throws SQLException {
        statement.setString(1, book.getBookId());
        statement.setString(2, book.getTitle());
        statement.setString(3, book.getCategoryId());
        statement.setString(4, book.getSecondaryCategoryId());
        statement.setString(5, book.getPublisherId());
        setInteger(statement, 6, book.getPublicationYear());
        statement.setInt(7, book.getMinReaderAge() == null ? 0 : book.getMinReaderAge());
        statement.setString(8, book.getStatus());
        statement.setString(9, book.getDescription());
    }

    private static void setInteger(PreparedStatement statement, int index, Integer value)
            throws SQLException {
        if (value == null) {
            statement.setNull(index, java.sql.Types.INTEGER);
        } else {
            statement.setInt(index, value);
        }
    }

    private static Book mapBook(ResultSet resultSet) throws SQLException {
        Book book = new Book();
        book.setBookId(resultSet.getString("book_id"));
        book.setTitle(resultSet.getString("title"));
        book.setCategoryId(resultSet.getString("category_id"));
        book.setSecondaryCategoryId(resultSet.getString("secondary_category_id"));
        book.setPublisherId(resultSet.getString("publisher_id"));
        int publicationYear = resultSet.getInt("publication_year");
        if (!resultSet.wasNull()) {
            book.setPublicationYear(publicationYear);
        }
        book.setMinReaderAge(resultSet.getInt("min_reader_age"));
        book.setStatus(resultSet.getString("status"));
        book.setDescription(resultSet.getString("description"));
        Timestamp createdAt = resultSet.getTimestamp("created_at");
        if (createdAt != null) {
            book.setCreatedAt(createdAt.toLocalDateTime());
        }
        Timestamp updatedAt = resultSet.getTimestamp("updated_at");
        if (updatedAt != null) {
            book.setUpdatedAt(updatedAt.toLocalDateTime());
        }
        return book;
    }

    private static void setGeneratedTimestamps(Connection connection, Book book)
            throws SQLException {
        String sql = "SELECT created_at, updated_at FROM books WHERE book_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, book.getBookId());
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    Timestamp createdAt = resultSet.getTimestamp("created_at");
                    if (createdAt != null) {
                        book.setCreatedAt(createdAt.toLocalDateTime());
                    }
                    Timestamp updatedAt = resultSet.getTimestamp("updated_at");
                    if (updatedAt != null) {
                        book.setUpdatedAt(updatedAt.toLocalDateTime());
                    }
                }
            }
        }
    }

    private static boolean exists(Connection connection, String bookId) throws SQLException {
        try (PreparedStatement statement =
                     connection.prepareStatement("SELECT 1 FROM books WHERE book_id = ?")) {
            statement.setString(1, bookId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }
}
