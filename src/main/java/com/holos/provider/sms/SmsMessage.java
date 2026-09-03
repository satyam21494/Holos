package com.holos.provider.sms;

import java.util.Objects;

public record SmsMessage(String tenantId, String toPhoneNumber, String body, String senderId,
                         String dltEntityId, String dltTemplateId) {

    public SmsMessage(String tenantId, String toPhoneNumber, String body) {
        this(tenantId, toPhoneNumber, body, null, null, null);
    }

    public SmsMessage {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(toPhoneNumber, "toPhoneNumber");
        Objects.requireNonNull(body, "body");
    }
}
