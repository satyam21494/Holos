package com.holos.voice;

public record TwilioOutboundCallCommand(
        String accountSid,
        String authToken,
        String fromNumber,
        String toNumber,
        String webhookUrl,
        String statusCallbackUrl
) {
}
