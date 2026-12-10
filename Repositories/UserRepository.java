package Repositories;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import Models.Librarian;
import Models.Manager;
import Models.User;

public class UserRepository {

    public List<User> all() throws SQLException {
        String sql = "SELECT user_id, role_id, created_at, updated_at, username, email, "
                + "password_hash, full_name, phone, status FROM `user` ORDER BY user_id";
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

    public Optional<User> findByUsername(String username) throws SQLException {
        String sql = "SELECT user_id, role_id, created_at, updated_at, username, email, "
                + "password_hash, full_name, phone, status FROM `user` WHERE username = ?";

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

    public Optional<User> findById(String userId) throws SQLException {
        String sql = "SELECT user_id, role_id, created_at, updated_at, username, email, "
                + "password_hash, full_name, phone, status FROM `user` WHERE user_id = ?";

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

    public Optional<Librarian> findLibrarianById(String userId) throws SQLException {
        String sql = "SELECT u.user_id, u.role_id, u.created_at, u.updated_at, u.username, "
                + "u.email, u.password_hash, u.full_name, u.phone, u.status, "
                + "l.warehouse_code, l.work_shift "
                + "FROM `user` u JOIN librarian l ON l.user_id = u.user_id WHERE u.user_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                Timestamp createdAt = resultSet.getTimestamp("created_at");
                return Optional.of(new Librarian(
                        resultSet.getString("user_id"),
                        resultSet.getString("role_id"),
                        createdAt == null ? LocalDateTime.now() : createdAt.toLocalDateTime(),
                        resultSet.getString("username"),
                        resultSet.getString("email"),
                        resultSet.getString("password_hash"),
                        resultSet.getString("full_name"),
                        resultSet.getString("phone"),
                        resultSet.getString("status"),
                        resultSet.getString("warehouse_code"),
                        resultSet.getString("work_shift")));
            }
        }
    }

    public Optional<Manager> findManagerById(String userId) throws SQLException {
        String sql = "SELECT u.user_id, u.role_id, u.created_at, u.updated_at, u.username, "
                + "u.email, u.password_hash, u.full_name, u.phone, u.status, "
                + "m.employee_code, m.office_location, m.appointed_at "
                + "FROM `user` u JOIN manager m ON m.user_id = u.user_id WHERE u.user_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                Timestamp createdAt = resultSet.getTimestamp("created_at");
                Date appointedAt = resultSet.getDate("appointed_at");
                LocalDate appointedLocalDate = appointedAt == null ? null : appointedAt.toLocalDate();
                return Optional.of(new Manager(
                        resultSet.getString("user_id"),
                        resultSet.getString("role_id"),
                        createdAt == null ? LocalDateTime.now() : createdAt.toLocalDateTime(),
                        resultSet.getString("username"),
                        resultSet.getString("email"),
                        resultSet.getString("password_hash"),
                        resultSet.getString("full_name"),
                        resultSet.getString("phone"),
                        resultSet.getString("status"),
                        resultSet.getString("employee_code"),
                        resultSet.getString("office_location"),
                        appointedLocalDate));
            }
        }
    }

    public boolean existsByUsername(String username) throws SQLException {
        return existsByColumn("username", username);
    }

    public boolean existsByEmail(String email) throws SQLException {
        return existsByColumn("email", email);
    }

    public boolean existsByUsername(String username, String excludedUserId)
            throws SQLException {
        return existsByColumn("username", username, excludedUserId);
    }

    public boolean existsByEmail(String email, String excludedUserId)
            throws SQLException {
        return existsByColumn("email", email, excludedUserId);
    }

    public boolean existsByPhone(String phone, String excludedUserId) throws SQLException {
        return existsByColumn("phone", phone, excludedUserId);
    }

    private boolean existsByColumn(String column, String value) throws SQLException {
        String sql = "SELECT 1 FROM `user` WHERE " + column + " = ? LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, value);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    private boolean existsByColumn(String column, String value, String excludedUserId)
            throws SQLException {
        String sql = "SELECT 1 FROM `user` WHERE " + column + " = ? "
                + "AND user_id <> ? LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, value);
            statement.setString(2, excludedUserId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public Optional<String> findRoleIdByName(String roleName) throws SQLException {
        String sql = "SELECT role_id FROM `role` WHERE role_name = ?";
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
        String sql = "SELECT role_name FROM `role` WHERE role_id = ?";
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

    public String getNextUserId(String roleName) throws SQLException {
        String prefix = switch (roleName) {
            case "Manager" -> "M";
            case "Librarian" -> "L";
            case "Reader" -> "R";
            default -> "";
        };
        String sql = "SELECT user_id FROM `user` WHERE user_id REGEXP ?";
        int maxSequence = 0;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "^" + prefix + "[0-9]+$");
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String userId = resultSet.getString("user_id");
                    maxSequence = Math.max(
                            maxSequence, Integer.parseInt(userId.substring(1)));
                }
            }
        }
        return String.format(java.util.Locale.ROOT, "%s%03d", prefix, maxSequence + 1);
    }

    public String insert(User user) throws SQLException {
        String sql = "INSERT INTO `user` (user_id, role_id, username, email, password_hash, "
                + "full_name, phone, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection()) {
            insertUser(connection, user, sql);
            return user.getUserId();
        }
    }

    public String insertLibrarian(User user) throws SQLException {
        return insertWithProfile(
                user, "INSERT INTO librarian (user_id) VALUES (?)");
    }

    public String insertManager(User user) throws SQLException {
        return insertWithProfile(
                user, "INSERT INTO manager (user_id) VALUES (?)");
    }

    public String insertReader(User user) throws SQLException {
        return insertWithProfile(
                user, "INSERT INTO reader (user_id) VALUES (?)");
    }

    private String insertWithProfile(User user, String insertProfileSql)
            throws SQLException {
        String insertUserSql = "INSERT INTO `user` (user_id, role_id, username, email, password_hash, "
                + "full_name, phone, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                insertUser(connection, user, insertUserSql);
                try (PreparedStatement statement =
                             connection.prepareStatement(insertProfileSql)) {
                    statement.setString(1, user.getUserId());
                    statement.executeUpdate();
                }
                connection.commit();
                return user.getUserId();
            } catch (SQLException exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }
                throw exception;
            }
        }
    }

    public int update(User user) throws SQLException {
        String sql = "UPDATE `user` SET role_id = ?, username = ?, email = ?, "
                + "full_name = ?, phone = ?, status = ? WHERE user_id = ?";

        try (Connection connection = DatabaseConnection.getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                bindUserUpdate(statement, user);
                return statement.executeUpdate();
            }
        }
    }

    public int updateLibrarianProfile(Librarian librarian) throws SQLException {
        String updateProfileSql =
                "UPDATE librarian SET warehouse_code = ?, work_shift = ? WHERE user_id = ?";
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int affected = updateUserProfile(connection, librarian);
                try (PreparedStatement statement = connection.prepareStatement(updateProfileSql)) {
                    statement.setString(1, librarian.getWarehouseCode());
                    statement.setString(2, librarian.getWorkShift());
                    statement.setString(3, librarian.getUserId());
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

    public int updateManagerProfile(Manager manager) throws SQLException {
        String updateProfileSql = "UPDATE manager SET employee_code = ?, office_location = ?, "
                + "appointed_at = ? WHERE user_id = ?";
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int affected = updateUserProfile(connection, manager);
                try (PreparedStatement statement = connection.prepareStatement(updateProfileSql)) {
                    statement.setString(1, manager.getEmployeeCode());
                    statement.setString(2, manager.getOfficeLocation());
                    if (manager.getAppointedAt() == null) {
                        statement.setNull(3, java.sql.Types.DATE);
                    } else {
                        statement.setDate(3, Date.valueOf(manager.getAppointedAt()));
                    }
                    statement.setString(4, manager.getUserId());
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

    private static int updateUserProfile(Connection connection, User user)
            throws SQLException {
        String sql = "UPDATE `user` SET role_id = ?, username = ?, email = ?, "
                + "full_name = ?, phone = ?, status = ? WHERE user_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bindUserUpdate(statement, user);
            return statement.executeUpdate();
        }
    }

    public int updatePasswordHash(
            String userId, String currentPasswordHash, String newPasswordHash)
            throws SQLException {
        String sql = "UPDATE `user` SET password_hash = ? "
                + "WHERE user_id = ? AND password_hash = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, newPasswordHash);
            statement.setString(2, userId);
            statement.setString(3, currentPasswordHash);
            return statement.executeUpdate();
        }
    }

    public int deleteById(String userId) throws SQLException {
        String sql = "DELETE FROM `user` WHERE user_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            return statement.executeUpdate();
        }
    }

    public boolean exists(String userId) throws SQLException {
        String sql = "SELECT 1 FROM `user` WHERE user_id = ? LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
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
                     connection.prepareStatement(
                             "SELECT created_at, updated_at FROM `user` WHERE user_id = ?")) {
            statement.setString(1, user.getUserId());
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    Timestamp createdAt = resultSet.getTimestamp("created_at");
                    if (createdAt != null) {
                        user.setCreatedAt(createdAt.toLocalDateTime());
                    }
                    Timestamp updatedAt = resultSet.getTimestamp("updated_at");
                    if (updatedAt != null) {
                        user.setUpdatedAt(updatedAt.toLocalDateTime());
                    }
                }
            }
        }
    }

    static void bindUserUpdate(PreparedStatement statement, User user) throws SQLException {
        statement.setString(1, user.getRoleId());
        statement.setString(2, user.getUsername());
        statement.setString(3, user.getEmail());
        statement.setString(4, user.getFullName());
        statement.setString(5, user.getPhone());
        statement.setString(6, user.getStatus());
        statement.setString(7, user.getUserId());
    }

    static User mapUser(ResultSet resultSet) throws SQLException {
        Timestamp createdAt = resultSet.getTimestamp("created_at");
        Timestamp updatedAt = resultSet.getTimestamp("updated_at");
        return new User(
                resultSet.getString("user_id"),
                resultSet.getString("role_id"),
                createdAt == null ? LocalDateTime.now() : createdAt.toLocalDateTime(),
                updatedAt == null ? LocalDateTime.now() : updatedAt.toLocalDateTime(),
                resultSet.getString("username"),
                resultSet.getString("email"),
                resultSet.getString("password_hash"),
                resultSet.getString("full_name"),
                resultSet.getString("phone"),
                resultSet.getString("status"));
    }

    private static void rollback(Connection connection, SQLException exception) {
        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            exception.addSuppressed(rollbackException);
        }
    }
}