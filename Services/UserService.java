package Services;

import Repositories.UserRepository;
import Utilities.ValidationUtil;
import Utilities.PasswordUtil;

import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

import Models.User;

public class UserService {
    private static final String ACTIVE = "active";
    private static final String RESTRICTED = "restricted";
    private static final String LOCKED = "locked";

    private final UserRepository repository;

    public UserService() {
        this(new UserRepository());
    }

    public UserService(UserRepository repository) {
        this.repository = Objects.requireNonNull(repository, "Object User Repository không được null");
    }

    public Optional<User> findById(String userId) {
        ValidationUtil.requireText(userId, "userId", 30);
        try {
            return repository.findById(userId);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể tìm kiếm người dùng với ID: " + userId, exception);
        }
    }

    public Optional<User> findByUsername(String username) {
        ValidationUtil.requireText(username, "username", 50);
        try {
            return repository.findByUsername(username);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể tìm kiếm người dùng với username: " + username, exception);
        }
    }

    public void create(String username, String email, String roleId, String password) {
        ValidationUtil.requireText(username, "username", 50);
        ValidationUtil.requireText(email, "email", 255);
        ValidationUtil.validateEmail(email);
        ValidationUtil.requireText(roleId, "roleId", 30);
        try {
            String roleName = repository.findRoleNameById(roleId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Không tìm thấy role: " + roleId));
            if (!"Librarian".equals(roleName)
                    && !"Manager".equals(roleName)
                    && !"Reader".equals(roleName)) {
                throw new IllegalArgumentException("Role không được hỗ trợ: " + roleName);
            }
            if (repository.existsByUsername(username)) {
                throw new IllegalArgumentException("Username đã được sử dụng");
            }
            if (repository.existsByEmail(email)) {
                throw new IllegalArgumentException("Email đã được sử dụng");
            }

            User user = new User();
            user.setUserId(repository.getNextUserId(roleName));
            user.setRoleId(roleId);
            user.setUsername(username);
            user.setEmail(email);
            prepareForCreate(user, password);
            try {
                if ("Librarian".equals(roleName)) {
                    repository.insertLibrarian(user);
                } else if ("Manager".equals(roleName)) {
                    repository.insertManager(user);
                } else {
                    repository.insertReader(user);
                }
            } finally {
                user.setPasswordHash(null);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể tạo người dùng với username: " + username, exception);
        }
    }

    static void prepareForCreate(User user, String password) {
        validateUserFields(user);
        PasswordUtil.validatePassword(password);
        if (user.getStatus() == null) {
            user.setStatus(ACTIVE);
        }
        validateUserStatus(user.getStatus());
        user.setPasswordHash(PasswordUtil.hash(password));
    }

    public void update(User user) {
        validateUserFields(user);
        validateUserStatus(user.getStatus());
        try {
            if (!repository.exists(user.getUserId())) {
                throw new IllegalArgumentException(
                        "Không tìm thấy người dùng với ID: " + user.getUserId());
            }
            if (repository.existsByUsername(user.getUsername(), user.getUserId())) {
                throw new IllegalArgumentException("Username đã được sử dụng");
            }
            if (repository.existsByEmail(user.getEmail(), user.getUserId())) {
                throw new IllegalArgumentException("Email đã được sử dụng");
            }
            int affected = repository.update(user);
            if (affected == 0) {
                throw new IllegalStateException("Không có dữ liệu người dùng nào được cập nhật");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể cập nhật người dùng với ID: " + user.getUserId(), exception);
        }
    }

    public void deleteById(String userId) {
        ValidationUtil.requireText(userId, "userId", 30);
        try {
            if (!repository.exists(userId)) {
                throw new IllegalArgumentException("Không tìm thấy người dùng với ID: " + userId);
            }
            int affected = repository.deleteById(userId);
            if (affected == 0) {
                throw new IllegalStateException("Không có dữ liệu người dùng nào được xóa");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể xóa người dùng với ID: " + userId, exception);
        }
    }

    static void validateUserFields(User user) {
        Objects.requireNonNull(user, "Object User không được null");
        ValidationUtil.requireText(user.getUserId(), "userId", 30);
        ValidationUtil.requireText(user.getRoleId(), "role", 30);
        ValidationUtil.requireText(user.getUsername(), "username", 50);
        ValidationUtil.requireText(user.getEmail(), "email", 255);
        ValidationUtil.validateEmail(user.getEmail());
        ValidationUtil.optionalText(user.getFullName(), "fullName", 150);
        ValidationUtil.optionalText(user.getPhone(), "phone", 10);
        if (user.getPhone() != null) {
            ValidationUtil.validatePhoneNumber(user.getPhone());
        }
    }

    static void validateUserStatus(String status) {
        ValidationUtil.oneOf(status, "status", ACTIVE, RESTRICTED, LOCKED);
    }
}