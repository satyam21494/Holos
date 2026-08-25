package com.holos.provider.whatsapp;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Inbound delivery-webhook protection for {@link WhatsAppController#deliveryWebhook} — the H1
 * finding in {@code docs/post-pr60-production-readiness-review.md}: the endpoint accepted any
 * caller's delivery-status claim with no verification at all. Twilio and Gupshup each have their
 * own webhook-authenticity scheme, but this endpoint is shared across whichever market-routed
 * provider actually sent a given message, so a single shared-secret baseline (the same
 * {@code isValidSharedSecret} pattern {@code AgentProperties.OpenAi} already uses for its own
 * webhook) is the safe, provider-agnostic first line of defense — set the same value here and on
 * the callback URL each provider is configured to post to (an {@code X-Webhook-Secret} header).
 * Disabled by default so existing deployments are not broken by this change landing; turn it on once
 * a secret is provisioned.
 */
@ConfigurationProperties(prefix = "agent.whatsapp.webhook")
public class WhatsAppWebhookProperties {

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
