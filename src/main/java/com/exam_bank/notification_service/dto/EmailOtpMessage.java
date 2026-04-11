package com.exam_bank.notification_service.dto;

public class EmailOtpMessage {

    private String email;
    private String otp;
    private String purpose;

    public EmailOtpMessage() {
    }

    public EmailOtpMessage(String email, String otp) {
        this.email = email;
        this.otp = otp;
    }

    public EmailOtpMessage(String email, String otp, String purpose) {
        this.email = email;
        this.otp = otp;
        this.purpose = purpose;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getOtp() {
        return otp;
    }

    public void setOtp(String otp) {
        this.otp = otp;
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
    }
}
