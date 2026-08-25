package com.holos.telephony.routing;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record EvaluateTelephonyRouteRequest(
        @NotBlank String destinationNumber,
        @NotBlank String countryIso,
        String region,
        String requestedCarrier,
        String callerIdentityId,
        String requestReference,
        @NotNull @Valid RiskSignals riskSignals
) {
}
