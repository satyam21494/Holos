package com.holos.telephony;

import java.time.Instant;

public record TenantPhoneNumberResponse(
        String phoneNumber,
        PhoneNumberSeries series,
        String provider,
        String friendlyName,
        Instant provisionedAt
) {

    public static TenantPhoneNumberResponse from(TenantPhoneNumber number) {
        return new TenantPhoneNumberResponse(
                number.getPhoneNumber(),
                number.getSeries(),
                number.getProvider(),
                number.getFriendlyName(),
                number.getProvisionedAt()
        );
    }
}
