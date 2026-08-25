package com.holos.telephony.routing;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record RecordRouteHealthRequest(
        @Min(0) int latencyMs,
        @Min(0) int jitterMs,
        @DecimalMin("1.0") @DecimalMax("5.0") double mos,
        @DecimalMin("0.0") @DecimalMax("100.0") double packetLossPct,
        String source,
        java.time.Instant measuredAt
) {
}
