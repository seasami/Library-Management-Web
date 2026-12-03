package Services;

import Repositories.ReaderRepository;
import Repositories.UserRepository;
import Utilities.PasswordUtil;
import Utilities.ValidationUtil;

import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

import Models.Reader;
import Models.User;

public class AuthService {
    private static final String READER_ROLE = "Reader";
    private static final String LOCKED = "locked";

    private final UserRepository userRepository;
    private final ReaderService readerService;

    private User currentUser;

    public AuthService() {
        this(new UserRepository(), new ReaderRepository());
    }

    public AuthService(UserRepository userRepository, ReaderRepository readerRepository) {
        this.userRepository = Objects.requireNonNull(userRepository, "Object User Repository không được null");
        this.readerService = new ReaderService(
                Objects.requireNonNull(readerRepository, "Object Reader Repository không được null"));
    }

    public synchronized String registerReader(String username, String email, String password) {
        ValidationUtil.requireText(username, "username", 50);
        ValidationUtil.requireText(email, "email", 255);
        ValidationUtil.validateEmail(email);

        Reader reader = new Reader();
        reader.setUsername(username);
        reader.setEmail(email);
        return registerReader(reader, password);
    }

    public synchronized String registerReader(Reader reader, String password) {
        Objects.requireNonNull(reader, "Object Reader không được null");
        PasswordUtil.validatePassword(password);

        try {
            String readerRoleId = userRepository.findRoleIdByName(READER_ROLE)
                    .orElseThrow(() -> new IllegalStateException(
                            "Không tìm thấy role: " + READER_ROLE));
            reader.setUserId(userRepository.getNextUserId(READER_ROLE));
            reader.setRoleId(readerRoleId);
            readerService.create(reader, password);
            return reader.getUserId();
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể đăng ký độc giả: " + exception.getMessage(), exception);
        }
    }

    public synchronized void login(String username, String password) {
        if (currentUser != null) {
            throw new IllegalStateException("Hãy đăng xuất trước khi đăng nhập tài khoản khác");
        }
        ValidationUtil.requireText(username, "username", 50);
        PasswordUtil.validatePassword(password);

        try {
            User user = userRepository.findByUsername(username)
                    .orElseThrow(() -> invalidCredentials());
            if (!PasswordUtil.matches(password, user.getPasswordHash())) {
                throw invalidCredentials();
            }
            if (LOCKED.equals(user.getStatus())) {
                throw new IllegalStateException("Tài khoản đã bị khóa");
            }

            currentUser = user;
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể đăng nhập", exception);
        }
    }

    public synchronized void changePassword(String currentPassword, String newPassword) {
        if (currentUser == null) {
            throw new IllegalStateException("Cần đăng nhập trước khi đổi mật khẩu");
        }
        PasswordUtil.validatePassword(newPassword);

        try {
            User latestUser = userRepository.findById(currentUser.getUserId())
                    .orElseThrow(() -> new IllegalStateException(
                            "Tài khoản đăng nhập không tồn tại"));
            if (!"active".equals(latestUser.getStatus())) {
                throw new IllegalStateException("Tài khoản không hoạt động");
            }
            if (!PasswordUtil.matches(currentPassword, latestUser.getPasswordHash())) {
                throw new IllegalArgumentException("Mật khẩu hiện tại không đúng");
            }
            if (PasswordUtil.matches(newPassword, latestUser.getPasswordHash())) {
                throw new IllegalArgumentException(
                        "Mật khẩu mới phải khác mật khẩu hiện tại");
            }

            String newPasswordHash = PasswordUtil.hash(newPassword);
            if (userRepository.updatePasswordHash(
                    latestUser.getUserId(),
                    latestUser.getPasswordHash(),
                    newPasswordHash) == 0) {
                throw new IllegalStateException(
                        "Không thể đổi mật khẩu vì thông tin tài khoản vừa thay đổi");
            }
            latestUser.setPasswordHash(newPasswordHash);
            currentUser = latestUser;
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể đổi mật khẩu", exception);
        }
    }

    public synchronized void logout() {
        currentUser = null;
    }

    public synchronized boolean isLoggedIn() {
        return currentUser != null;
    }

    public synchronized Optional<String> getCurrentUserId() {
        return currentUser == null
                ? Optional.empty()
                : Optional.of(currentUser.getUserId());
    }

    public synchronized String requireRole(String roleName) {
        return requireAnyRole(roleName);
    }

    public synchronized String requireLibrarian() {
        return requireRole("Librarian");
    }

    public synchronized String requireManager() {
        return requireRole("Manager");
    }

    public synchronized String requireReader() {
        return requireRole("Reader");
    }

    private String requireAnyRole(String... roleNames) {
        if (currentUser == null) {
            throw new IllegalStateException("Cần đăng nhập trước khi thực hiện thao tác");
        }
        try {
            User latestUser = userRepository.findById(currentUser.getUserId())
                    .orElseThrow(() -> new IllegalStateException(
                            "Tài khoản đăng nhập không tồn tại"));
            if (!"active".equals(latestUser.getStatus())) {
                throw new IllegalStateException("Tài khoản không hoạt động");
            }
            String latestRoleName = userRepository.findRoleNameById(latestUser.getRoleId())
                    .orElseThrow(() -> new IllegalStateException(
                            "Không tìm thấy role cho tài khoản"));
            boolean authorized = false;
            for (String roleName : roleNames) {
                if (Objects.equals(latestRoleName, roleName)) {
                    authorized = true;
                    break;
                }
            }
            if (!authorized) {
                throw new IllegalStateException("Không có quyền thực hiện thao tác này");
            }
            currentUser = latestUser;
            return latestUser.getUserId();
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể xác minh quyền tài khoản", exception);
        }
    }

    private static IllegalArgumentException invalidCredentials() {
        return new IllegalArgumentException("Tên đăng nhập hoặc mật khẩu không đúng");
    }
}