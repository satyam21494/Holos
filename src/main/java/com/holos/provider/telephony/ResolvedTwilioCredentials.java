package com.holos.provider.telephony;

/** {@code credentialSource} is what {@code TwilioSmsClient.send} checks to decide whether this
 * send must be metered back to the tenant -- see {@link TelephonyCredentialSource}'s own javadoc. */
public record ResolvedTwilioCredentials(
        String accountSid, String authToken, String fromNumber, TelephonyCredentialSource credentialSource
) {
}
