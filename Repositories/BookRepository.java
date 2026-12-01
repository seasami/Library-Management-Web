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
                + "created_at, updated_at, available_copies FROM book ORDER BY book_id";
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
                + "created_at, updated_at, available_copies FROM book WHERE title = ?";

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
                + "min_reader_age, status, description, created_at, updated_at, "
                + "available_copies FROM book WHERE book_id = ?";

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

    public String insert(Book book) throws SQLException {
        String sql = "INSERT INTO book (book_id, title, category_id, secondary_category_id, "
                + "publisher_id, "
                + "publication_year, min_reader_age, status, description) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindBook(statement, book);
            statement.executeUpdate();
            setGeneratedTimestamps(connection, book);
            return book.getBookId();
        }
    }

    public int update(Book book) throws SQLException {
        String sql = "UPDATE book SET title = ?, category_id = ?, "
                + "secondary_category_id = ?, publisher_id = ?, publication_year = ?, "
                + "min_reader_age = ?, status = ?, description = ? "
                + "WHERE book_id = ?";

        try (Connection connection = DatabaseConnection.getConnection()) {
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
                int affected = statement.executeUpdate();
                setGeneratedTimestamps(connection, book);
                return affected;
            }
        }
    }

    public int deleteById(String bookId) throws SQLException {
        String sql = "DELETE FROM book WHERE book_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, bookId);
            return statement.executeUpdate();
        }
    }

    public boolean exists(String bookId) throws SQLException {
        String sql = "SELECT 1 FROM book WHERE book_id = ? LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, bookId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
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
        int publicationYear = resultSet.getInt("publication_year");
        Integer mappedPublicationYear = resultSet.wasNull() ? null : publicationYear;
        int minReaderAge = resultSet.getInt("min_reader_age");
        Timestamp createdAt = resultSet.getTimestamp("created_at");
        Timestamp updatedAt = resultSet.getTimestamp("updated_at");
        Book book = new Book(
                resultSet.getString("book_id"),
                resultSet.getString("title"),
                resultSet.getString("category_id"),
                resultSet.getString("secondary_category_id"),
                resultSet.getString("publisher_id"),
                mappedPublicationYear,
                minReaderAge,
                resultSet.getString("status"),
                resultSet.getString("description"),
                createdAt == null ? null : createdAt.toLocalDateTime(),
                updatedAt == null ? null : updatedAt.toLocalDateTime());
        book.setAvailableCopies(resultSet.getInt("available_copies"));
        return book;
    }

    private static void setGeneratedTimestamps(Connection connection, Book book)
            throws SQLException {
        String sql = "SELECT created_at, updated_at FROM book WHERE book_id = ?";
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
}