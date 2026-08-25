package com.holos.provider.plivo;

/**
 * Whether a live call session belongs to the tenant asking to act on it. {@link PlivoSipReferService}
 * validates the trunk domain and target format, but neither of those checks whether {@code sessionId}
 * is actually this tenant's own call — a tenant admin authorized on their own tenant could otherwise
 * submit another tenant's live {@code sessionId}/{@code callId} and trigger a transfer for a call they
 * don't own. A narrow port (rather than depending on {@code BankingVoiceAgentService} directly) keeps
 * this check trivially fakeable in a unit test, the same shape {@link SipReferCommandPort} already is.
 */
public interface CallSessionOwnershipPort {
    boolean belongsToTenant(String tenantId, String sessionId);
}
