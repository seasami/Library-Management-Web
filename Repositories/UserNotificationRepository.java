package Repositories;

import Models.UserNotification;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class UserNotificationRepository {
    public List<UserNotification> findUnreadByUserId(String userId) throws SQLException {
        String sql = "SELECT message, created_at FROM user_notification "
                + "WHERE recipient_user_id = ? AND read_at IS NULL ORDER BY created_at, notification_id";
        List<UserNotification> notifications = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    Timestamp createdAt = resultSet.getTimestamp("created_at");
                    notifications.add(new UserNotification(
                            resultSet.getString("message"),
                            createdAt == null ? null : createdAt.toLocalDateTime()));
                }
            }
        }
        return notifications;
    }

    public int markAllRead(String userId, LocalDateTime readAt) throws SQLException {
        String sql = "UPDATE user_notification SET read_at = ? "
                + "WHERE recipient_user_id = ? AND read_at IS NULL";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setTimestamp(1, Timestamp.valueOf(readAt));
            statement.setString(2, userId);
            return statement.executeUpdate();
        }
    }

    static void insertForUser(Connection connection, String userId, String message)
            throws SQLException {
        String sql = "INSERT INTO user_notification (recipient_user_id, message) VALUES (?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            statement.setString(2, message);
            statement.executeUpdate();
        }
    }

    static void insertForActiveLibrarians(Connection connection, String message)
            throws SQLException {
        String sql = "INSERT INTO user_notification (recipient_user_id, message) "
                + "SELECT u.user_id, ? FROM `user` u "
                + "JOIN `role` r ON r.role_id = u.role_id "
                + "WHERE r.role_name = 'Librarian' AND u.status = 'active'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, message);
            statement.executeUpdate();
        }
    }
}
