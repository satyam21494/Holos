package com.holos.voice;

public record TwilioOutboundCallResult(
        String callSid,
        String status
) {
}
