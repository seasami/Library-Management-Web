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
        this.repository = Objects.requireNonNull(repository, "repository không được null");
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

    public void create(Reader reader) {
        UserService.validateForCreate(reader);
        validateReader(reader);
        try {
            repository.insert(reader);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Không thể tạo độc giả với ID: " + reader.getUserId(), exception);
        }
    }

    public void update(Reader reader) {
        UserService.validateForUpdate(reader);
        validateReader(reader);
        try {
            repository.update(reader);
        } catch (SQLException exception) {
            System.err.println("Lỗi khi cập nhật độc giả với ID: " + exception.getMessage());
        }
    }

    public void deleteById(String userId) {
        ServiceValidator.requireText(userId, "userId", 30);
        try {
            repository.deleteById(userId);
        } catch (SQLException exception) {
            System.err.println("Lỗi khi xóa độc giả với ID: " + exception.getMessage());
        }
    }

    private static void validateReader(Reader reader) {
        ServiceValidator.requireText(reader.getCitizenId(), "citizenId", 12);
        ServiceValidator.digitsWithLeadingZero(reader.getCitizenId(), "citizenId", 12);
    }
}
