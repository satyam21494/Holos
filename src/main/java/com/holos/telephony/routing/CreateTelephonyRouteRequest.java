package com.holos.telephony.routing;

import com.holos.provider.telephony.TelephonyCredentialProvider;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateTelephonyRouteRequest(
        @NotNull TelephonyCredentialProvider provider,
        @NotBlank String name,
        @NotBlank String countryIso,
        String region,
        @NotBlank String carrierName,
        String trunkReference,
        @Min(0) int priority,
        @Positive Integer maxLatencyMs,
        @Positive Integer maxJitterMs,
        Double minMos
) {
}
