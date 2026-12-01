package Models;

import java.time.LocalDateTime;

public class RenewalRequest {
    private long requestId;
    private String detailId;
    private String slipId;
    private String copyId;
    private String readerId;
    private String requestedBy;
    private int extensionDays;
    private String requestStatus;
    private String decisionNote;
    private LocalDateTime requestedAt;
    private String decidedBy;
    private LocalDateTime decidedAt;

    public RenewalRequest() {
    }

    public RenewalRequest(
            long requestId,
            String detailId,
            String slipId,
            String copyId,
            String readerId,
            String requestedBy,
            int extensionDays,
            String requestStatus,
            String decisionNote,
            LocalDateTime requestedAt,
            String decidedBy,
            LocalDateTime decidedAt) {
        this.requestId = requestId;
        this.detailId = detailId;
        this.slipId = slipId;
        this.copyId = copyId;
        this.readerId = readerId;
        this.requestedBy = requestedBy;
        this.extensionDays = extensionDays;
        this.requestStatus = requestStatus;
        this.decisionNote = decisionNote;
        this.requestedAt = requestedAt;
        this.decidedBy = decidedBy;
        this.decidedAt = decidedAt;
    }

    public long getRequestId() {
        return requestId;
    }

    public String getDetailId() {
        return detailId;
    }

    public String getSlipId() {
        return slipId;
    }

    public String getCopyId() {
        return copyId;
    }

    public String getReaderId() {
        return readerId;
    }

    public String getRequestedBy() {
        return requestedBy;
    }

    public int getExtensionDays() {
        return extensionDays;
    }

    public String getRequestStatus() {
        return requestStatus;
    }

    public void setRequestStatus(String requestStatus) {
        this.requestStatus = requestStatus;
    }

    public String getDecisionNote() {
        return decisionNote;
    }

    public void setDecisionNote(String decisionNote) {
        this.decisionNote = decisionNote;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public String getDecidedBy() {
        return decidedBy;
    }
    
    public void setDecidedBy(String decidedBy) {
        this.decidedBy = decidedBy;
    }

    public LocalDateTime getDecidedAt() {
        return decidedAt;
    }

    public void setDecidedAt(LocalDateTime decidedAt) {
        this.decidedAt = decidedAt;
    }
}