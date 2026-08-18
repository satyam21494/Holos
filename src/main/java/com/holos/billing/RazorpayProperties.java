package com.holos.billing;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Razorpay account credentials, Basic-Auth'd as {@code key_id}:{@code key_secret} on every call. */
@ConfigurationProperties(prefix = "agent.razorpay")
public class RazorpayProperties {

    private String keyId = "";
    private String keySecret = "";
    private String baseUrl = "https://api.razorpay.com";

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getKeyId() {
        return keyId;
    }

    public void setKeyId(String keyId) {
        this.keyId = keyId;
    }

    public String getKeySecret() {
        return keySecret;
    }

    public void setKeySecret(String keySecret) {
        this.keySecret = keySecret;
    }
}
