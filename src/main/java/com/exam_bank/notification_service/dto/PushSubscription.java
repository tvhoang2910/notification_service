package com.exam_bank.notification_service.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class PushSubscription {

    private String endpoint;

    @JsonProperty("p256dh")
    private String p256dh;

    private String auth;

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getP256dh() {
        return p256dh;
    }

    public void setP256dh(String p256dh) {
        this.p256dh = p256dh;
    }

    public String getAuth() {
        return auth;
    }

    public void setAuth(String auth) {
        this.auth = auth;
    }
}
