package com.holos.provider.telephony;

public record ResolvedExotelCredentials(
        String accountSid,
        String apiKey,
        String apiToken,
        String subdomain,
        String smsSenderId,
        String smsDltEntityId,
        String smsDltTemplateId
) {
}
