package com.holos.billing;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Unlike {@code SmsWebhookProperties}/{@code WhatsAppWebhookProperties}, there is no
 * {@code validateWebhook} on/off switch here -- those guard low-stakes delivery-status metadata and
 * default to off so an existing deployment isn't broken by the setting landing. This webhook moves
 * a real financial status (an invoice going from ISSUED to PAID), so {@link RazorpayWebhookController}
 * always requires a valid signature; an unconfigured {@link #webhookSecret} means every request is
 * rejected, not silently accepted. Generate the secret in the Razorpay Dashboard under
 * Settings -> Webhooks when creating the webhook (a different secret from {@code key_id}/
 * {@code key_secret} -- see {@link RazorpayProperties}).
 */
@ConfigurationProperties(prefix = "agent.razorpay-webhook")
public class RazorpayWebhookProperties {

    private String webhookSecret = "";

    public String getWebhookSecret() {
        return webhookSecret;
    }

    public void setWebhookSecret(String webhookSecret) {
        this.webhookSecret = webhookSecret;
    }
}
