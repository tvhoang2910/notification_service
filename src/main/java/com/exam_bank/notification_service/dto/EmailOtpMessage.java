package com.exam_bank.notification_service.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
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

}
