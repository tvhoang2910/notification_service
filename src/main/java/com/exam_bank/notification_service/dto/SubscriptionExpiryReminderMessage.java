package com.exam_bank.notification_service.dto;

import java.math.BigDecimal;

public class SubscriptionExpiryReminderMessage {

    private Long subscriptionId;
    private Long subscriberUserId;
    private String userEmail;
    private String userFullName;
    private String planName;
    private BigDecimal purchasedPrice;
    private String expiresAt;
    private String remindedAt;

    public Long getSubscriptionId() {
        return subscriptionId;
    }

    public void setSubscriptionId(Long subscriptionId) {
        this.subscriptionId = subscriptionId;
    }

    public Long getSubscriberUserId() {
        return subscriberUserId;
    }

    public void setSubscriberUserId(Long subscriberUserId) {
        this.subscriberUserId = subscriberUserId;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    public String getUserFullName() {
        return userFullName;
    }

    public void setUserFullName(String userFullName) {
        this.userFullName = userFullName;
    }

    public String getPlanName() {
        return planName;
    }

    public void setPlanName(String planName) {
        this.planName = planName;
    }

    public BigDecimal getPurchasedPrice() {
        return purchasedPrice;
    }

    public void setPurchasedPrice(BigDecimal purchasedPrice) {
        this.purchasedPrice = purchasedPrice;
    }

    public String getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(String expiresAt) {
        this.expiresAt = expiresAt;
    }

    public String getRemindedAt() {
        return remindedAt;
    }

    public void setRemindedAt(String remindedAt) {
        this.remindedAt = remindedAt;
    }
}
