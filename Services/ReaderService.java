package Services;

import Repositories.ReaderRepository;

import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

import Models.Reader;

public class ReaderService {
    private final ReaderRepository repository;

    public ReaderService() {
        this(new ReaderRepository());
    }

    public ReaderService(ReaderRepository repository) {
        this.repository = Objects.requireNonNull(repository, "Object Reader Repository không được null");
    }

    public Optional<Reader> findById(String userId) {
        ServiceValidator.requireText(userId, "userId", 30);
        try {
            return repository.findById(userId);
        } catch (SQLException exception) {
            System.err.println("Lỗi khi tìm kiếm độc giả với ID: " + exception.getMessage());
            return Optional.empty();
        }
    }

    public void create(Reader reader, String password) {
        validateReader(reader);
        UserService.prepareForCreate(reader, password);
        try {
            repository.insert(reader);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể tạo độc giả với ID: " + reader.getUserId(), exception);
        } finally {
            reader.setPasswordHash(null);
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
        ServiceValidator.requireText(userId, "userId", 30);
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
        ServiceValidator.optionalText(reader.getCitizenId(), "citizenId", 20);
        if (reader.getCitizenId() != null) {
            ServiceValidator.digitsWithLeadingZero(reader.getCitizenId(), "citizenId", 12);
        }
    }
}