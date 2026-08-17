package com.holos.telephony;

import jakarta.validation.constraints.NotNull;

public record ProvisionNumberRequest(
        @NotNull PhoneNumberSeries series,
        String friendlyName
) {
}
