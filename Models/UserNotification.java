package Models;

import java.time.LocalDateTime;

public class UserNotification {
    private final String message;
    private final LocalDateTime createdAt;

    public UserNotification(String message, LocalDateTime createdAt) {
        this.message = message;
        this.createdAt = createdAt;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
