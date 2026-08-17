package com.holos.provider.whatsapp;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Gupshup official BSP (Business Solution Provider) account credentials — WhatsApp-only in this
 * codebase, unlike Exotel/Twilio which double as telephony providers, so this is its own
 * {@code @ConfigurationProperties} class rather than a nested block on {@link
 * com.holos.config.AgentProperties.Voice}.
 */
@ConfigurationProperties(prefix = "agent.gupshup")
public class GupshupProperties {

    private String apiKey = "";
    /** The WhatsApp Business API phone number registered against {@link #appName}. */
    private String sourceNumber = "";
    /** The Gupshup app name registered against {@link #sourceNumber} — required on every send. */
    private String appName = "";

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getSourceNumber() {
        return sourceNumber;
    }

    public void setSourceNumber(String sourceNumber) {
        this.sourceNumber = sourceNumber;
    }

    public String getAppName() {
        return appName;
    }

    public void setAppName(String appName) {
        this.appName = appName;
    }
}
