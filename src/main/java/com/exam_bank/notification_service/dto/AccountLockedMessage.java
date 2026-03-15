package com.exam_bank.notification_service.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AccountLockedMessage {

    private String email;
    private String fullName;
    private String reason;
    private String changedBy;
    private String changedAt;

    public AccountLockedMessage() {
    }

    public AccountLockedMessage(String email, String fullName, String reason, String changedBy, String changedAt) {
        this.email = email;
        this.fullName = fullName;
        this.reason = reason;
        this.changedBy = changedBy;
        this.changedAt = changedAt;
    }
}
