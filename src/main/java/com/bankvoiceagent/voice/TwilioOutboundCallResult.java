package com.bankvoiceagent.voice;

public record TwilioOutboundCallResult(
        String callSid,
        String status
) {
}
