package com.bankvoiceagent.integration;

public record NotificationResult(boolean sent, String providerReference, String message) {

    public static NotificationResult sent(String providerReference) {
        return new NotificationResult(true, providerReference, "Notification sent.");
    }

    public static NotificationResult failed(String message) {
        return new NotificationResult(false, null, message);
    }
}
