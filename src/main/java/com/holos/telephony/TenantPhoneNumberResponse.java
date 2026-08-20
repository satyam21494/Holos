package com.holos.telephony;

import java.time.Instant;

/**
 * {@code id} is the number's own primary key, and it is here because
 * {@code NumberProvisioningController.bindAgent} is addressed as
 * {@code PUT /phone-numbers/{numberId}/agent} — without it in the list response, a client had no
 * way to learn the id it needs to bind an agent, so the binding endpoint was unreachable from any
 * UI. Found while building the tenant console (2026-08-20 frontend audit).
 */
public record TenantPhoneNumberResponse(
        Long id,
        String phoneNumber,
        PhoneNumberSeries series,
        String provider,
        String friendlyName,
        Instant provisionedAt,
        String agentId
) {

    /** {@code agentId} is null here -- callers that know the bound agent's external id use
     * {@link #from(TenantPhoneNumber, String)} instead; resolving it always requires a second
     * lookup this record has no repository access to perform itself. */
    public static TenantPhoneNumberResponse from(TenantPhoneNumber number) {
        return from(number, null);
    }

    public static TenantPhoneNumberResponse from(TenantPhoneNumber number, String agentId) {
        return new TenantPhoneNumberResponse(
                number.getId(),
                number.getPhoneNumber(),
                number.getSeries(),
                number.getProvider(),
                number.getFriendlyName(),
                number.getProvisionedAt(),
                agentId
        );
    }
}
