package Services;

import Repositories.ReaderRepository;
import Repositories.UserRepository;
import Utilities.PasswordUtil;
import Utilities.ValidationUtil;
import Utilities.ValidationUtil;

import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

import Models.Reader;

public class ReaderService {
    private static final String READER_ROLE_ID = "RD";
    private static final String READER_ROLE_NAME = "Reader";

    private final ReaderRepository repository;
    private final UserRepository userRepository;

    public ReaderService() {
        this(new ReaderRepository(), new UserRepository());
    }

    public ReaderService(ReaderRepository repository) {
        this(repository, new UserRepository());
    }

    public ReaderService(ReaderRepository repository, UserRepository userRepository) {
        this.repository = Objects.requireNonNull(repository, "Object Reader Repository không được null");
        this.userRepository = Objects.requireNonNull(
                userRepository, "Object User Repository không được null");
    }

    public Optional<Reader> findById(String userId) {
        ValidationUtil.requireText(userId, "userId", 30);
        try {
            return repository.findById(userId);
        } catch (SQLException exception) {
            System.err.println("Lỗi khi tìm kiếm độc giả với ID: " + exception.getMessage());
            return Optional.empty();
        }
    }

    public Optional<Reader> findByUsername(String username) {
        ValidationUtil.requireText(username, "username", 30);
        try {
            return repository.findByUsername(username);
        } catch (SQLException exception) {
            System.err.println("Lỗi khi tìm kiếm độc giả với username: " + exception.getMessage());
            return Optional.empty();
        }
    }

    public void create(Reader reader, String password) {
        validateReader(reader);
        UserService.validateUserFields(reader);
        PasswordUtil.validatePassword(password);
        try {
            if (userRepository.existsByUsername(reader.getUsername())) {
                throw new IllegalArgumentException("Username đã được sử dụng");
            }
            if (userRepository.existsByEmail(reader.getEmail())) {
                throw new IllegalArgumentException("Email đã được sử dụng");
            }

            UserService.prepareForCreate(reader, password);
            repository.insert(reader);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể tạo độc giả với ID: " + reader.getUserId()
                            + ": " + exception.getMessage(), exception);
        } finally {
            reader.setPasswordHash(null);
        }
    }

    public String create(String username, String email, String password) {
        ValidationUtil.requireText(username, "username", 50);
        ValidationUtil.requireText(email, "email", 255);
        ValidationUtil.validateEmail(email);

        try {
            Reader reader = new Reader();
            reader.setUserId(userRepository.getNextUserId(READER_ROLE_NAME));
            reader.setRoleId(READER_ROLE_ID);
            reader.setUsername(username);
            reader.setEmail(email);
            create(reader, password);
            return reader.getUserId();
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể tạo độc giả với username: " + username, exception);
        }
    }

    public void update(Reader reader) {
        UserService.validateUserFields(reader);
        UserService.validateUserStatus(reader.getStatus());
        validateReader(reader);
        try {
            if (!repository.exists(reader.getUserId())) {
                throw new IllegalArgumentException(
                        "Không tìm thấy độc giả: " + reader.getUserId());
            }
            int affected = repository.update(reader);
            if (affected == 0) {
                throw new IllegalStateException("Không có dữ liệu độc giả nào được cập nhật");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể cập nhật độc giả với ID: " + reader.getUserId(), exception);
        }
    }

    public void deleteById(String userId) {
        ValidationUtil.requireText(userId, "userId", 30);
        try {
            if (!repository.exists(userId)) {
                throw new IllegalArgumentException("Không tìm thấy độc giả: " + userId);
            }
            int affected = repository.deleteById(userId);
            if (affected == 0) {
                throw new IllegalStateException("Không có dữ liệu độc giả nào được xóa");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể xóa độc giả với ID: " + userId, exception);
        }
    }

    private static void validateReader(Reader reader) {
        ValidationUtil.optionalText(reader.getCitizenId(), "citizenId", 20);
        if (reader.getCitizenId() != null) {
            ValidationUtil.validateCitizenId(reader.getCitizenId());
        }
    }
}