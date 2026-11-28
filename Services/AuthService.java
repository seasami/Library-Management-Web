package Services;

import Repositories.ReaderRepository;
import Repositories.UserRepository;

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
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository không được null");
        this.readerService = new ReaderService(
                Objects.requireNonNull(readerRepository, "readerRepository không được null"));
    }

    public synchronized String registerReader(Reader reader, String password) {
        Objects.requireNonNull(reader, "reader không được null");
        validatePassword(password);

        try {
            String readerRoleId = userRepository.findRoleIdByName(READER_ROLE)
                    .orElseThrow(() -> new IllegalStateException(
                            "Không tìm thấy role: " + READER_ROLE));
            reader.setUserId(userRepository.getNextUserId());
            reader.setRoleId(readerRoleId);
            reader.setPasswordHash(PasswordHasher.hash(password));
            try {
                readerService.create(reader);
                return reader.getUserId();
            } finally {
                reader.setPasswordHash(null);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể đăng ký độc giả", exception);
        }
    }

    public synchronized void login(String username, String password) {
        if (currentUser != null) {
            throw new IllegalStateException("Hãy đăng xuất trước khi đăng nhập tài khoản khác");
        }
        ServiceValidator.requireText(username, "username", 50);
        validatePassword(password);

        try {
            User user = userRepository.findByUsername(username)
                    .orElseThrow(() -> invalidCredentials());
            if (!PasswordHasher.matches(password, user.getPasswordHash())) {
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
                            "Tài khoản đăng nhập không còn tồn tại"));
            if (!"active".equals(latestUser.getStatus())) {
                throw new IllegalStateException("Tài khoản không ở trạng thái hoạt động");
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
                    "Không thể xác minh quyền tài khoản đang đăng nhập", exception);
        }
    }

    private static void validatePassword(String password) {
        ServiceValidator.requireText(password, "password", 128);
        if (password.length() < 8) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất 8 ký tự");
        }
    }

    private static IllegalArgumentException invalidCredentials() {
        return new IllegalArgumentException("Tên đăng nhập hoặc mật khẩu không đúng");
    }
}