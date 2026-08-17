package com.holos.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "agent.livekit")
public class LiveKitProperties {

    private boolean enabled = false;
    private String apiKey = "devkey";
    private String apiSecret = "3f9c2a7e5b1d4f6890c3a2e7b5d1f4a6c9e2b7d5f1a4c6e9b2d7f5a1c4e6b9d2";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getApiSecret() {
        return apiSecret;
    }

    public void setApiSecret(String apiSecret) {
        this.apiSecret = apiSecret;
    }
}
