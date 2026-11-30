package Models;

import java.time.LocalDateTime;

public class ReaderSubscription {
    private String subscriptionId;
    private String readerId;
    private String planId;
    private LocalDateTime startedAt;
    private LocalDateTime expiresAt;
    private String subscriptionStatus;
    private LocalDateTime createdAt;

    public ReaderSubscription() {
    }

    public ReaderSubscription(String subscriptionId, String readerId, String planId, LocalDateTime startedAt,
            LocalDateTime expiresAt, String subscriptionStatus, LocalDateTime createdAt) {
        this.subscriptionId = subscriptionId;
        this.readerId = readerId;
        this.planId = planId;
        this.startedAt = startedAt;
        this.expiresAt = expiresAt;
        this.subscriptionStatus = subscriptionStatus;
        this.createdAt = createdAt;
    }

    public String getSubscriptionId() {
        return subscriptionId;
    }

    public void setSubscriptionId(String subscriptionId) {
        this.subscriptionId = subscriptionId;
    }

    public String getReaderId() {
        return readerId;
    }

    public void setReaderId(String readerId) {
        this.readerId = readerId;
    }

    public String getPlanId() {
        return planId;
    }

    public void setPlanId(String planId) {
        this.planId = planId;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public String getSubscriptionStatus() {
        return subscriptionStatus;
    }

    public void setSubscriptionStatus(String subscriptionStatus) {
        this.subscriptionStatus = subscriptionStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
