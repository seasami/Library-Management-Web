package Repositories;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import Models.Reader;

public class ReaderRepository {
    private final SubscriptionRepository subscriptionRepository;

    public ReaderRepository() {
        this(new SubscriptionRepository());
    }

    public ReaderRepository(SubscriptionRepository subscriptionRepository) {
        this.subscriptionRepository = Objects.requireNonNull(
                subscriptionRepository, "SubscriptionRepository không được null");
    }

    public List<Reader> all() throws SQLException {
        String sql = "SELECT u.user_id, u.role_id, u.created_at, u.updated_at, u.username, "
                + "u.email, u.password_hash, u.full_name, u.phone, u.status, "
                + "r.date_of_birth, r.citizen_id "
                + "FROM `user` u JOIN reader r ON r.user_id = u.user_id "
                + "ORDER BY u.user_id";
        List<Reader> readers = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                readers.add(mapReader(resultSet));
            }
        }
        return readers;
    }

    public Optional<Reader> findById(String userId) throws SQLException {
        String sql = "SELECT u.user_id, u.role_id, u.created_at, u.updated_at, u.username, "
                + "u.email, u.password_hash, u.full_name, u.phone, u.status, "
                + "r.date_of_birth, r.citizen_id "
                + "FROM `user` u JOIN reader r ON r.user_id = u.user_id WHERE u.user_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(mapReader(resultSet))
                        : Optional.empty();
            }
        }
    }

    public Optional<Reader> findByUsername(String username) throws SQLException {
        String sql = "SELECT u.user_id, u.role_id, u.created_at, u.updated_at, u.username, "
                + "u.email, u.password_hash, u.full_name, u.phone, u.status, "
                + "r.date_of_birth, r.citizen_id "
                + "FROM `user` u JOIN reader r ON r.user_id = u.user_id "
                + "WHERE u.username = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(mapReader(resultSet))
                        : Optional.empty();
            }
        }
    }

    public String insert(Reader reader) throws SQLException {
        String insertReaderSql = "INSERT INTO reader (user_id, date_of_birth, citizen_id) "
                + "VALUES (?, ?, ?)";
        String INSERT_USER_SQL = "INSERT INTO `user` "
            + "(user_id, role_id, username, email, password_hash, full_name, phone, status) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                UserRepository.insertUser(connection, reader, INSERT_USER_SQL);
                try (PreparedStatement statement = connection.prepareStatement(insertReaderSql)) {
                    statement.setString(1, reader.getUserId());
                    setDate(statement, 2, reader.getDob());
                    statement.setString(3, reader.getCitizenId());
                    statement.executeUpdate();
                }
                connection.commit();
                return reader.getUserId();
            } catch (SQLException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    public int update(Reader reader) throws SQLException {
        String updateReaderSql = "UPDATE reader SET date_of_birth = ?, citizen_id = ? "
                + "WHERE user_id = ?";
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String updateUserSql = "UPDATE `user` SET role_id = ?, username = ?, email = ?, "
                        + "full_name = ?, phone = ?, status = ? WHERE user_id = ?";
                int affected;
                try (PreparedStatement statement = connection.prepareStatement(updateUserSql)) {
                    UserRepository.bindUserUpdate(statement, reader);
                    affected = statement.executeUpdate();
                }

                try (PreparedStatement statement = connection.prepareStatement(updateReaderSql)) {
                    setDate(statement, 1, reader.getDob());
                    statement.setString(2, reader.getCitizenId());
                    statement.setString(3, reader.getUserId());
                    affected += statement.executeUpdate();
                }
                connection.commit();
                return affected;
            } catch (SQLException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    public int deleteById(String userId) throws SQLException {
        String sql = "DELETE FROM `user` WHERE user_id = ? AND EXISTS "
                + "(SELECT 1 FROM reader WHERE reader.user_id = `user`.user_id)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            return statement.executeUpdate();
        }
    }

    public boolean exists(String userId) throws SQLException {
        String sql = "SELECT 1 FROM reader WHERE user_id = ? LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public boolean existsByCitizenId(String citizenId, String excludedUserId)
            throws SQLException {
        String sql = "SELECT 1 FROM reader WHERE citizen_id = ? "
                + "AND user_id <> ? LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, citizenId);
            statement.setString(2, excludedUserId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public boolean hasActiveSubscription(String readerId, LocalDateTime at)
            throws SQLException {
        return subscriptionRepository.hasActiveSubscription(readerId, at);
    }

    public Optional<String> findActiveSubscriptionPlanName(String readerId, LocalDateTime at)
            throws SQLException {
        return subscriptionRepository.findActivePlanName(readerId, at);
    }

    private static Reader mapReader(ResultSet resultSet) throws SQLException {
        Date dateOfBirth = resultSet.getDate("date_of_birth");
        Timestamp createdAt = resultSet.getTimestamp("created_at");
        Timestamp updatedAt = resultSet.getTimestamp("updated_at");
        return new Reader(
                resultSet.getString("user_id"),
                resultSet.getString("role_id"),
                createdAt == null ? LocalDateTime.now() : createdAt.toLocalDateTime(),
                resultSet.getString("username"),
                resultSet.getString("email"),
                resultSet.getString("password_hash"),
                resultSet.getString("full_name"),
                resultSet.getString("phone"),
                resultSet.getString("status"),
                dateOfBirth == null ? null : dateOfBirth.toLocalDate(),
                updatedAt == null ? null : updatedAt.toLocalDateTime(),
                resultSet.getString("citizen_id"));
    }

    private static void setDate(PreparedStatement statement, int index, java.time.LocalDate date)
            throws SQLException {
        if (date == null) {
            statement.setNull(index, java.sql.Types.DATE);
        } else {
            statement.setDate(index, Date.valueOf(date));
        }
    }

    private static void rollback(Connection connection, SQLException exception) {
        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            exception.addSuppressed(rollbackException);
        }
    }
}