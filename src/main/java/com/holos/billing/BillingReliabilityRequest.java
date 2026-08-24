package com.holos.billing;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record BillingReliabilityRequest(
        @NotNull BillingReliabilityState state,
        @Size(max = 500) String reason,
        Instant retryAfter
) {
}
