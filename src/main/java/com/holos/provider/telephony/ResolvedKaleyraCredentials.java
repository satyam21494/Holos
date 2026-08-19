package com.holos.provider.telephony;

/** {@code credentialSource} is what {@code KaleyraSmsClient.send} checks to decide whether this
 * send must be metered back to the tenant -- see {@link TelephonyCredentialSource}'s own javadoc.
 * Mirrors {@link ResolvedExotelCredentials}; {@code apiKey} holds Kaleyra's single secret (there is
 * no separate account-level api-token the way Exotel has both an api-key and an api-token). */
public record ResolvedKaleyraCredentials(
        String sid,
        String apiKey,
        String domain,
        String smsSenderId,
        String smsDltEntityId,
        String smsDltTemplateId,
        TelephonyCredentialSource credentialSource
) {
}
