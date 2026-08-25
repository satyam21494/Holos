package com.holos.provider.telephony;

public record ResolvedPlivoCredentials(
        String authId,
        String authToken,
        TelephonyCredentialSource source
) {
}
