package Services;

import Models.UserNotification;
import Repositories.UserNotificationRepository;
import Utilities.DateUtil;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

public class UserNotificationService {
    private final AuthService authService;
    private final UserNotificationRepository notificationRepository;

    public UserNotificationService(AuthService authService) {
        this(authService, new UserNotificationRepository());
    }

    public UserNotificationService(
            AuthService authService, UserNotificationRepository notificationRepository) {
        this.authService = Objects.requireNonNull(authService, "AuthService không được null");
        this.notificationRepository = Objects.requireNonNull(
                notificationRepository, "UserNotificationRepository không được null");
    }

    public void displayUnreadNotifications() {
        String userId = authService.getCurrentUserId()
                .orElseThrow(() -> new IllegalStateException(
                        "Cần đăng nhập để xem thông báo"));
        try {
            List<UserNotification> notifications =
                    notificationRepository.findUnreadByUserId(userId);
            if (notifications.isEmpty()) {
                return;
            }

            System.out.println("\n=== THÔNG BÁO CHƯA ĐỌC ===");
            for (UserNotification notification : notifications) {
                System.out.printf(
                        "[%s] %s%n",
                        notification.getCreatedAt() == null
                                ? "Chưa rõ thời gian"
                                : DateUtil.format(notification.getCreatedAt().toLocalDate()),
                        notification.getMessage());
            }
            notificationRepository.markAllRead(userId, DateUtil.now());
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể tải thông báo", exception);
        }
    }
}
