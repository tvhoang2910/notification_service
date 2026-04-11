package com.exam_bank.notification_service.dto;

public class AccountUnlockedMessage {

    private String email;
    private String fullName;
    private String reason;
    private String changedBy;
    private String changedAt;

    public AccountUnlockedMessage() {
    }

    public AccountUnlockedMessage(String email, String fullName, String reason, String changedBy, String changedAt) {
        this.email = email;
        this.fullName = fullName;
        this.reason = reason;
        this.changedBy = changedBy;
        this.changedAt = changedAt;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getChangedBy() {
        return changedBy;
    }

    public void setChangedBy(String changedBy) {
        this.changedBy = changedBy;
    }

    public String getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(String changedAt) {
        this.changedAt = changedAt;
    }
}
