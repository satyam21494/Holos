package com.holos.telephony.routing;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpsertTelephonyGeoPolicyRequest(
        @NotNull TelephonyRouteDirection direction,
        @NotBlank String countryIso,
        String region,
        @NotNull TelephonyRouteAction action,
        @Min(0) @Max(100) int suspiciousScoreThreshold,
        @Min(1) Integer maxCallsPerHour
) {
}
