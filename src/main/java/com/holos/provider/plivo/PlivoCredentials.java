package com.holos.provider.plivo;

import com.holos.provider.telephony.ResolvedPlivoCredentials;

public record PlivoCredentials(String authId, String authToken) {

    public static PlivoCredentials from(ResolvedPlivoCredentials credentials) {
        return new PlivoCredentials(credentials.authId(), credentials.authToken());
    }

    public void requireConfigured() {
        if (authId == null || authId.isBlank() || authToken == null || authToken.isBlank()) {
            throw new PlivoApiException("Plivo credentials are not configured for this tenant.", null);
        }
    }
}
