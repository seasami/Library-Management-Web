package Repositories;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import Models.ReaderSubscription;

public class SubscriptionRepository {
    public List<ReaderSubscription> all() throws SQLException {
        String sql = "SELECT subscription_id, reader_id, plan_id, started_at, expires_at, "
                + "subscription_status, created_at FROM reader_subscription "
                + "ORDER BY subscription_id";
        List<ReaderSubscription> subscriptions = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                Timestamp startedAt = resultSet.getTimestamp("started_at");
                Timestamp expiresAt = resultSet.getTimestamp("expires_at");
                Timestamp createdAt = resultSet.getTimestamp("created_at");
                subscriptions.add(new ReaderSubscription(
                        resultSet.getString("subscription_id"),
                        resultSet.getString("reader_id"),
                        resultSet.getString("plan_id"),
                        startedAt == null ? null : startedAt.toLocalDateTime(),
                        expiresAt == null ? null : expiresAt.toLocalDateTime(),
                        resultSet.getString("subscription_status"),
                        createdAt == null ? null : createdAt.toLocalDateTime()));
            }
        }
        return subscriptions;
    }

    public boolean hasActiveSubscription(String readerId, LocalDateTime at)
            throws SQLException {
        Objects.requireNonNull(readerId, "readerId không được null");
        Objects.requireNonNull(at, "at không được null");

        String sql = "SELECT 1 FROM reader_subscription WHERE reader_id = ? "
                + "AND subscription_status = 'active' AND started_at <= ? "
                + "AND expires_at > ? LIMIT 1";
        Timestamp timestamp = Timestamp.valueOf(at);
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, readerId);
            statement.setTimestamp(2, timestamp);
            statement.setTimestamp(3, timestamp);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public Optional<String> findActivePlanName(String readerId, LocalDateTime at)
            throws SQLException {
        Objects.requireNonNull(readerId, "readerId không được null");
        Objects.requireNonNull(at, "at không được null");
        String sql = "SELECT p.plan_name FROM reader_subscription rs "
                + "JOIN subscription_plan p ON p.plan_id = rs.plan_id "
                + "WHERE rs.reader_id = ? AND rs.subscription_status = 'active' "
                + "AND rs.started_at <= ? AND rs.expires_at > ? "
                + "ORDER BY rs.expires_at DESC LIMIT 1";
        Timestamp timestamp = Timestamp.valueOf(at);
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, readerId);
            statement.setTimestamp(2, timestamp);
            statement.setTimestamp(3, timestamp);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(resultSet.getString("plan_name"))
                        : Optional.empty();
            }
        }
    }
}