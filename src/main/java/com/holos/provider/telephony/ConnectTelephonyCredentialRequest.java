package com.holos.provider.telephony;

import jakarta.validation.constraints.NotBlank;

/** {@code apiKey} is Exotel-only (its API key, distinct from the API token in {@code authToken});
 * unused for Twilio. {@code fromNumber} is Twilio-only. {@code subdomain}/{@code smsSenderId}/
 * {@code smsDltEntityId}/{@code smsDltTemplateId} are Exotel-only -- see
 * {@link TenantTelephonyCredential}'s own javadoc for the full per-provider field mapping. */
public record ConnectTelephonyCredentialRequest(
        @NotBlank String accountSid,
        @NotBlank String authToken,
        String apiKey,
        String fromNumber,
        String subdomain,
        String smsSenderId,
        String smsDltEntityId,
        String smsDltTemplateId,
        // C4: only used as the rotation-audit actor when no real authenticated principal is
        // present (agent.security.enabled=false deployments/tests) -- AuthenticatedActor always
        // prefers the real one. Optional; a real deployment never needs to set this.
        String rotatedBy
) {
}
