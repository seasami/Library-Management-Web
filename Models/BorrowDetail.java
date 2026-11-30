package Models;

import java.time.LocalDateTime;

public class BorrowDetail {
    private String detailId;
    private String slipId;
    private String copyId;
    private LocalDateTime dueAt;
    private int renewalCount;
    private LocalDateTime returnedAt;
    private String returnCondition;
    private String returnConfirmedBy;
    private String note;

    public BorrowDetail() {
    }

    public BorrowDetail(String detailId, String slipId, String copyId, LocalDateTime dueAt,
            LocalDateTime returnedAt, String returnCondition, String returnConfirmedBy, String note) {
        this.detailId = detailId;
        this.slipId = slipId;
        this.copyId = copyId;
        this.dueAt = dueAt;
        this.returnedAt = returnedAt;
        this.returnCondition = returnCondition;
        this.returnConfirmedBy = returnConfirmedBy;
        this.note = note;
    }

    public String getDetailId() {
        return detailId;
    }

    public void setDetailId(String detailId) {
        this.detailId = detailId;
    }

    public String getSlipId() {
        return slipId;
    }

    public void setSlipId(String slipId) {
        this.slipId = slipId;
    }

    public String getCopyId() {
        return copyId;
    }

    public void setCopyId(String copyId) {
        this.copyId = copyId;
    }

    public LocalDateTime getDueAt() {
        return dueAt;
    }

    public void setDueAt(LocalDateTime dueAt) {
        this.dueAt = dueAt;
    }

    public int getRenewalCount() {
        return renewalCount;
    }

    public void setRenewalCount(int renewalCount) {
        this.renewalCount = renewalCount;
    }

    public LocalDateTime getReturnedAt() {
        return returnedAt;
    }

    public void setReturnedAt(LocalDateTime returnedAt) {
        this.returnedAt = returnedAt;
    }

    public String getReturnCondition() {
        return returnCondition;
    }

    public void setReturnCondition(String returnCondition) {
        this.returnCondition = returnCondition;
    }

    public String getReturnConfirmedBy() {
        return returnConfirmedBy;
    }

    public void setReturnConfirmedBy(String returnConfirmedBy) {
        this.returnConfirmedBy = returnConfirmedBy;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
