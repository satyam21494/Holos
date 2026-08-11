package com.bankvoiceagent.voice;

public record DemoCallResponse(
        String provider,
        String callSid,
        String status,
        String fromNumber,
        String toNumber,
        String webhookUrl
) {
}
