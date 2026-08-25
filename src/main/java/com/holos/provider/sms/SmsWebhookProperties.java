package com.holos.provider.sms;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Inbound delivery-webhook protection for {@code SmsAndRecordingCallbackController#smsDelivery} —
 * the H1 finding in {@code docs/post-pr60-production-readiness-review.md}, mirroring
 * {@code WhatsAppWebhookProperties}'s own reasoning: the endpoint is shared across whichever
 * market-routed provider (Twilio, Exotel, Kaleyra) actually sent a given message, so a single
 * provider-agnostic shared-secret baseline is the safe first line of defense. Disabled by default so
 * existing deployments are not broken by this change landing.
 */
@ConfigurationProperties(prefix = "agent.sms.webhook")
public class SmsWebhookProperties {

    private boolean validateWebhook = false;
    private String webhookSecret = "";

    public boolean isValidateWebhook() {
        return validateWebhook;
    }

    public void setValidateWebhook(boolean validateWebhook) {
        this.validateWebhook = validateWebhook;
    }

    public String getWebhookSecret() {
        return webhookSecret;
    }

    public void setWebhookSecret(String webhookSecret) {
        this.webhookSecret = webhookSecret;
    }
}
