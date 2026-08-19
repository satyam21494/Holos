package com.holos.provider.telephony;

/** {@code credentialSource} is what {@code ExotelSmsClient.send} checks to decide whether this
 * send must be metered back to the tenant -- see {@link TelephonyCredentialSource}'s own javadoc. */
public record ResolvedExotelCredentials(
        String accountSid,
        String apiKey,
        String apiToken,
        String subdomain,
        String smsSenderId,
        String smsDltEntityId,
        String smsDltTemplateId,
        TelephonyCredentialSource credentialSource
) {
}
