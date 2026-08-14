package com.bankvoiceagent.handoff;

public record HandoffResult(
        boolean accepted,
        String providerReference,
        String message
) {

    public static HandoffResult accepted(String providerReference, String message) {
        return new HandoffResult(true, providerReference, message);
    }

    public static HandoffResult rejected(String message) {
        return new HandoffResult(false, null, message);
    }
}
