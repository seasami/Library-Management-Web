package Repositories;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import Models.User;

public class UserRepository {
    public List<User> all() throws SQLException {
        return findAll();
    }

    public Optional<User> findByUsername(String username) throws SQLException {
        String sql = "SELECT user_id, role_id, created_at, username, email, "
                + "password_hash, full_name, phone, status FROM users WHERE username = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(mapUser(resultSet))
                        : Optional.empty();
            }
        }
    }

    public Optional<String> findRoleIdByName(String roleName) throws SQLException {
        String sql = "SELECT role_id FROM roles WHERE role_name = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, roleName);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(resultSet.getString("role_id"))
                        : Optional.empty();
            }
        }
    }

    public Optional<String> findRoleNameById(String roleId) throws SQLException {
        String sql = "SELECT role_name FROM roles WHERE role_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, roleId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(resultSet.getString("role_name"))
                        : Optional.empty();
            }
        }
    }

    public String getNextUserId() throws SQLException {
        String sql = "SELECT user_id FROM users WHERE user_id REGEXP '^U[0-9]+$'";
        int maxSequence = 0;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                String userId = resultSet.getString("user_id");
                maxSequence = Math.max(maxSequence, Integer.parseInt(userId.substring(1)));
            }
        }
        return String.format(java.util.Locale.ROOT, "U%03d", maxSequence + 1);
    }

    public Optional<User> findById(String userId) throws SQLException {
        String sql = "SELECT user_id, role_id, created_at, username, email, "
                + "password_hash, full_name, phone, status FROM users WHERE user_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(mapUser(resultSet))
                        : Optional.empty();
            }
        }
    }

    public List<User> findAll() throws SQLException {
        String sql = "SELECT user_id, role_id, created_at, username, email, "
                + "password_hash, full_name, phone, status FROM users ORDER BY user_id";
        List<User> users = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                users.add(mapUser(resultSet));
            }
        }
        return users;
    }

    public void insert(User user) throws SQLException {
        String sql = "INSERT INTO users (user_id, role_id, username, email, password_hash, "
                + "full_name, phone, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection()) {
            insertUser(connection, user, sql);
        }
    }

    public void update(User user) throws SQLException {
        String sql = "UPDATE users SET role_id = ?, username = ?, email = ?, password_hash = ?, "
                + "full_name = ?, phone = ?, status = ? WHERE user_id = ?";

        try (Connection connection = DatabaseConnection.getConnection()) {
            if (!exists(connection, user.getUserId())) {
                throw new SQLException("User ID không tồn tại: " + user.getUserId());
            }
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                bindUserUpdate(statement, user);
                statement.executeUpdate();
            }
        }
    }

    public void deleteById(String userId) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            if (!exists(connection, userId)) {
                throw new SQLException("User ID không tồn tại: " + userId);
            }
        }
        String sql = "DELETE FROM users WHERE user_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            statement.executeUpdate();
        }
    }

    static void insertUser(Connection connection, User user, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, user.getUserId());
            statement.setString(2, user.getRoleId());
            statement.setString(3, user.getUsername());
            statement.setString(4, user.getEmail());
            statement.setString(5, user.getPasswordHash());
            statement.setString(6, user.getFullName());
            statement.setString(7, user.getPhone());
            statement.setString(8, user.getStatus());
            statement.executeUpdate();
        }
        try (PreparedStatement statement =
                     connection.prepareStatement("SELECT created_at FROM users WHERE user_id = ?")) {
            statement.setString(1, user.getUserId());
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    Timestamp createdAt = resultSet.getTimestamp("created_at");
                    if (createdAt != null) {
                        user.setCreatedAt(createdAt.toLocalDateTime());
                    }
                }
            }
        }
    }

    static void bindUserUpdate(PreparedStatement statement, User user) throws SQLException {
        statement.setString(1, user.getRoleId());
        statement.setString(2, user.getUsername());
        statement.setString(3, user.getEmail());
        statement.setString(4, user.getPasswordHash());
        statement.setString(5, user.getFullName());
        statement.setString(6, user.getPhone());
        statement.setString(7, user.getStatus());
        statement.setString(8, user.getUserId());
    }

    static User mapUser(ResultSet resultSet) throws SQLException {
        User user = new User();
        user.setUserId(resultSet.getString("user_id"));
        user.setRoleId(resultSet.getString("role_id"));
        user.setUsername(resultSet.getString("username"));
        user.setEmail(resultSet.getString("email"));
        user.setPasswordHash(resultSet.getString("password_hash"));
        user.setFullName(resultSet.getString("full_name"));
        user.setPhone(resultSet.getString("phone"));
        user.setStatus(resultSet.getString("status"));
        Timestamp createdAt = resultSet.getTimestamp("created_at");
        if (createdAt != null) {
            user.setCreatedAt(createdAt.toLocalDateTime());
        }
        return user;
    }

    static boolean exists(Connection connection, String userId) throws SQLException {
        try (PreparedStatement statement =
                     connection.prepareStatement("SELECT 1 FROM users WHERE user_id = ?")) {
            statement.setString(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }
}
