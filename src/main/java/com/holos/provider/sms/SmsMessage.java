package com.holos.provider.sms;

import java.util.Objects;

public record SmsMessage(String tenantId, String toPhoneNumber, String body) {

    public SmsMessage {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(toPhoneNumber, "toPhoneNumber");
        Objects.requireNonNull(body, "body");
    }
}
