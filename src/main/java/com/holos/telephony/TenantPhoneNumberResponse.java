package com.holos.telephony;

import java.time.Instant;

public record TenantPhoneNumberResponse(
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
                number.getPhoneNumber(),
                number.getSeries(),
                number.getProvider(),
                number.getFriendlyName(),
                number.getProvisionedAt(),
                agentId
        );
    }
}
