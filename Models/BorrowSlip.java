package Models;

import java.time.LocalDateTime;

public class BorrowSlip {
    private String slipId;
    private String readerId;
    private String reviewBy;
    private LocalDateTime borrowedAt;
    private LocalDateTime dueAt;
    private LocalDateTime returnedAt;
    private String bookTitle;
    private String slipStatus;
    private String note;

    public BorrowSlip() {
    }

    public BorrowSlip(String slipId, String readerId, String reviewBy, LocalDateTime borrowedAt,
            String slipStatus, String note) {
        this.slipId = slipId;
        this.readerId = readerId;
        this.reviewBy = reviewBy;
        this.borrowedAt = borrowedAt;
        this.slipStatus = slipStatus;
        this.note = note;
    }

    public String getSlipId() {
        return slipId;
    }

    public void setSlipId(String slipId) {
        this.slipId = slipId;
    }

    public String getReaderId() {
        return readerId;
    }

    public void setReaderId(String readerId) {
        this.readerId = readerId;
    }

    public String getReviewBy() {
        return reviewBy;
    }

    public void setReviewBy(String reviewBy) {
        this.reviewBy = reviewBy;
    }

    public LocalDateTime getBorrowedAt() {
        return borrowedAt;
    }

    public void setBorrowedAt(LocalDateTime borrowedAt) {
        this.borrowedAt = borrowedAt;
    }

    public LocalDateTime getDueAt() {
        return dueAt;
    }

    public void setDueAt(LocalDateTime dueAt) {
        this.dueAt = dueAt;
    }

    public LocalDateTime getReturnedAt() {
        return returnedAt;
    }

    public void setReturnedAt(LocalDateTime returnedAt) {
        this.returnedAt = returnedAt;
    }

    public String getBookTitle() {
        return bookTitle;
    }

    public void setBookTitle(String bookTitle) {
        this.bookTitle = bookTitle;
    }

    public String getSlipStatus() {
        return slipStatus;
    }

    public void setSlipStatus(String slipStatus) {
        this.slipStatus = slipStatus;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
