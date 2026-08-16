package com.holos.provider.whatsapp;

import java.util.Objects;

public record WhatsAppMessage(String tenantId, String toPhoneNumber, String body) {

    public WhatsAppMessage {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(toPhoneNumber, "toPhoneNumber");
        Objects.requireNonNull(body, "body");
    }
}
