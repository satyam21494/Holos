package com.holos.provider.telephony;

import java.time.Instant;

/** {@code authToken}/{@code apiKey} are always masked -- read paths never echo a full stored
 * secret back out, the same defensive posture {@code CrmConnectionResponse} already applies to
 * its own {@code accessToken}. */
public record TenantTelephonyCredentialResponse(
        TelephonyCredentialProvider provider,
        TelephonyCredentialSource credentialSource,
        String accountSid,
        String maskedAuthToken,
        String maskedApiKey,
        String fromNumber,
        String subdomain,
        String smsSenderId,
        boolean enabled,
        Instant createdAt,
        Instant rotatedAt,
        String rotatedBy
) {

    public static TenantTelephonyCredentialResponse from(TenantTelephonyCredential credential) {
        return new TenantTelephonyCredentialResponse(
                credential.getProvider(),
                credential.getCredentialSource(),
                credential.getAccountSid(),
                mask(credential.getAuthToken()),
                mask(credential.getApiKey()),
                credential.getFromNumber(),
                credential.getSubdomain(),
                credential.getSmsSenderId(),
                credential.isEnabled(),
                credential.getCreatedAt(),
                credential.getRotatedAt(),
                credential.getRotatedBy()
        );
    }

    private static String mask(String secret) {
        if (secret == null) {
            return null;
        }
        if (secret.length() <= 4) {
            return "****";
        }
        return "*".repeat(secret.length() - 4) + secret.substring(secret.length() - 4);
    }
}
