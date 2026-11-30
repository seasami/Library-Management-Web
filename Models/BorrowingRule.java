package Models;

import java.time.LocalDateTime;

public class BorrowingRule {
    private String ruleId;
    private String ruleName;
    private String readerType;
    private Integer maxBooks;
    private Integer loanDays;
    private Integer maxRenewals;
    private Integer maxRenewalDays;
    private Boolean isActive;
    private String updatedBy;
    private LocalDateTime updatedAt;

    public BorrowingRule() {
    }

    public BorrowingRule(String ruleId, String ruleName, String readerType, Integer maxBooks, Integer loanDays,
            Boolean isActive, String updatedBy, LocalDateTime updatedAt) {
        this.ruleId = ruleId;
        this.ruleName = ruleName;
        this.readerType = readerType;
        this.maxBooks = maxBooks;
        this.loanDays = loanDays;
        this.isActive = isActive;
        this.updatedBy = updatedBy;
        this.updatedAt = updatedAt;
    }

    public String getRuleId() {
        return ruleId;
    }

    public void setRuleId(String ruleId) {
        this.ruleId = ruleId;
    }

    public String getRuleName() {
        return ruleName;
    }

    public void setRuleName(String ruleName) {
        this.ruleName = ruleName;
    }

    public String getReaderType() {
        return readerType;
    }

    public void setReaderType(String readerType) {
        this.readerType = readerType;
    }

    public Integer getMaxBooks() {
        return maxBooks;
    }

    public void setMaxBooks(Integer maxBooks) {
        this.maxBooks = maxBooks;
    }

    public Integer getLoanDays() {
        return loanDays;
    }

    public void setLoanDays(Integer loanDays) {
        this.loanDays = loanDays;
    }

    public Integer getMaxRenewals() {
        return maxRenewals;
    }

    public void setMaxRenewals(Integer maxRenewals) {
        this.maxRenewals = maxRenewals;
    }

    public Integer getMaxRenewalDays() {
        return maxRenewalDays;
    }

    public void setMaxRenewalDays(Integer maxRenewalDays) {
        this.maxRenewalDays = maxRenewalDays;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
