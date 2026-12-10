package Services;

import Repositories.ReaderRepository;
import Repositories.UserRepository;
import Utilities.DateUtil;
import Utilities.PasswordUtil;
import Utilities.ValidationUtil;

import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

import Models.Librarian;
import Models.Manager;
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

    public synchronized Optional<User> getCurrentUser() {
        if (currentUser == null) {
            return Optional.empty();
        }
        try {
            Optional<User> latestUser = userRepository.findById(currentUser.getUserId());
            latestUser.ifPresent(user -> currentUser = user);
            return latestUser;
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải thông tin tài khoản", exception);
        }
    }

    public synchronized Optional<String> getCurrentRoleName() {
        Optional<User> user = getCurrentUser();
        if (user.isEmpty()) {
            return Optional.empty();
        }
        try {
            return userRepository.findRoleNameById(user.get().getRoleId());
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể xác định vai trò tài khoản", exception);
        }
    }

    public synchronized Optional<Reader> getCurrentReader() {
        Optional<String> userId = getCurrentUserId();
        if (userId.isEmpty()) {
            return Optional.empty();
        }
        return readerService.findById(userId.get());
    }

    public synchronized Optional<String> getCurrentSubscriptionPlanName() {
        Optional<String> userId = getCurrentUserId();
        if (userId.isEmpty()) {
            return Optional.empty();
        }
        return readerService.findActiveSubscriptionPlanName(userId.get(), DateUtil.now());
    }

    public synchronized void updateCurrentUserProfile(User updatedProfile) {
        Objects.requireNonNull(updatedProfile, "Hồ sơ không được null");
        User current = getCurrentUser().orElseThrow(() -> new IllegalStateException(
                "Cần đăng nhập để cập nhật hồ sơ"));
        if (!current.getUserId().equals(updatedProfile.getUserId())
                || !current.getRoleId().equals(updatedProfile.getRoleId())
                || !current.getStatus().equals(updatedProfile.getStatus())) {
            throw new IllegalArgumentException(
                    "Không thể thay đổi ID, vai trò hoặc trạng thái tài khoản trong hồ sơ");
        }
        UserService.validateUserFields(updatedProfile);
        UserService.validateUserStatus(updatedProfile.getStatus());

        try {
            if (!(updatedProfile instanceof Reader)) {
                if (userRepository.existsByUsername(
                        updatedProfile.getUsername(), updatedProfile.getUserId())) {
                    throw new IllegalArgumentException("Username đã được sử dụng");
                }
                if (userRepository.existsByEmail(
                        updatedProfile.getEmail(), updatedProfile.getUserId())) {
                    throw new IllegalArgumentException("Email đã được sử dụng");
                }
            }

            if (updatedProfile instanceof Reader) {
                readerService.update((Reader) updatedProfile);
            } else if (updatedProfile instanceof Librarian) {
                Librarian librarian = (Librarian) updatedProfile;
                ValidationUtil.optionalText(librarian.getWarehouseCode(), "warehouseCode", 30);
                ValidationUtil.optionalText(librarian.getWorkShift(), "workShift", 30);
                if (userRepository.updateLibrarianProfile(librarian) == 0) {
                    throw new IllegalStateException("Không có dữ liệu hồ sơ nào được cập nhật");
                }
            } else if (updatedProfile instanceof Manager) {
                Manager manager = (Manager) updatedProfile;
                ValidationUtil.optionalText(manager.getEmployeeCode(), "employeeCode", 30);
                ValidationUtil.optionalText(manager.getOfficeLocation(), "officeLocation", 100);
                if (userRepository.updateManagerProfile(manager) == 0) {
                    throw new IllegalStateException("Không có dữ liệu hồ sơ nào được cập nhật");
                }
            } else {
                throw new IllegalArgumentException("Loại hồ sơ không được hỗ trợ");
            }
            currentUser = userRepository.findById(current.getUserId())
                    .orElseThrow(() -> new IllegalStateException(
                            "Không tìm thấy tài khoản sau khi cập nhật hồ sơ"));
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể cập nhật hồ sơ", exception);
        }
    }

    public synchronized Optional<Librarian> getCurrentLibrarian() {
        Optional<String> userId = getCurrentUserId();
        if (userId.isEmpty()) {
            return Optional.empty();
        }
        try {
            return userRepository.findLibrarianById(userId.get());
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải hồ sơ thủ thư", exception);
        }
    }

    public synchronized Optional<Manager> getCurrentManager() {
        Optional<String> userId = getCurrentUserId();
        if (userId.isEmpty()) {
            return Optional.empty();
        }
        try {
            return userRepository.findManagerById(userId.get());
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải hồ sơ quản lý", exception);
        }
    }

    public synchronized Optional<String> getCurrentUserId() {
        return currentUser == null
                ? Optional.empty()
                : Optional.of(currentUser.getUserId());
    }

    public synchronized boolean roleValidate(String roleName) {
        Objects.requireNonNull(roleName, "Tên vai trò không được null");
        Optional<String> currentRoleName = getCurrentRoleName();
        if (currentRoleName.isEmpty()) {
            throw new IllegalStateException("Cần có vai trò để sử dụng chức năng này.");
        } else if (!currentRoleName.get().equalsIgnoreCase(roleName)) {
            throw new IllegalStateException("Vai trò hiện tại không hợp lệ: " + currentRoleName.get());
        }
        return true;
    }

    public synchronized boolean requireLibrarian() {
        if (!roleValidate("Librarian")) {
            throw new IllegalStateException("Chức năng này chỉ dành cho thủ thư.");
        }
        return true;
    }

    public synchronized boolean requireManager() {
        if (!roleValidate("Manager")) {
            throw new IllegalStateException("Chức năng này chỉ dành cho quản lý.");
        }
        return true;
    }

    public synchronized boolean requireReader() {
        if (!roleValidate("Reader")) {
            throw new IllegalStateException("Chức năng này chỉ dành cho độc giả.");
        }
        User user = getCurrentUser().orElseThrow(() -> new IllegalStateException(
                "Cần đăng nhập để sử dụng chức năng này."));
        if ("restricted".equals(user.getStatus())) {
            throw new IllegalStateException(
                    "Tài khoản bị hạn chế, chỉ có thể đăng xuất và trả sách tại thư viện.");
        }
        return true;
    }

    public synchronized boolean requireLoggedIn() {
        if (!isLoggedIn()) {
            throw new IllegalStateException("Cần đăng nhập để sử dụng chức năng này.");
        }
        return true;
    }

    private static IllegalArgumentException invalidCredentials() {
        return new IllegalArgumentException("Tên đăng nhập hoặc mật khẩu không đúng");
    }
}