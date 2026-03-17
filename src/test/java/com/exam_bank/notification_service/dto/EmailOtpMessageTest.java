package com.exam_bank.notification_service.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EmailOtpMessageTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldDeserializeFromAuthServiceJsonPayload() throws Exception {
        String json = "{\"email\":\"user@gmail.com\",\"otp\":\"123456\",\"purpose\":\"EMAIL_VERIFICATION\"}";

        EmailOtpMessage message = objectMapper.readValue(json, EmailOtpMessage.class);

        assertThat(message.getEmail()).isEqualTo("user@gmail.com");
        assertThat(message.getOtp()).isEqualTo("123456");
        assertThat(message.getPurpose()).isEqualTo("EMAIL_VERIFICATION");
    }
}
