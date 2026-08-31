package com.holos.provider.telephony;

/** {@code credentialSource} is what {@code HolosGatewaySmsClient.sendWithResult} checks to decide
 * whether this send must be metered back to the tenant -- see {@link TelephonyCredentialSource}'s
 * own javadoc. Structurally identical to {@link ResolvedExotelCredentials} on purpose: Holos's
 * in-house gateway is scaffolded to the same shape so it drops into the existing resolver/routing/
 * metering code paths without special-casing. */
public record ResolvedHolosGatewayCredentials(
        String accountId,
        String apiKey,
        String apiToken,
        String baseHost,
        String smsSenderId,
        String smsDltEntityId,
        String smsDltTemplateId,
        TelephonyCredentialSource credentialSource
) {
}
