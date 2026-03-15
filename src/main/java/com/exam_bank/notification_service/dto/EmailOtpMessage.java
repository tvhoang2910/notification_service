package com.exam_bank.notification_service.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EmailOtpMessage {

    private String email;
    private String otp;

    public EmailOtpMessage() {
    }

    public EmailOtpMessage(String email, String otp) {
        this.email = email;
        this.otp = otp;
    }

}
