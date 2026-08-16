package com.holos.metering;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * One metered fact: this tenant consumed this much of this component on this call.
 *
 * <p>Deliberately per-component rather than a single blended per-call cost, matching how the
 * platform is priced — a call that resolves through a deterministic workflow with no LLM call has a
 * different cost shape than one that falls back to the model, and that difference has to survive
 * into the ledger for gross margin to be computable per call rather than only in aggregate.
 */
public record UsageEvent(
        String tenantId,
        String callId,
        UsageComponent component,
        BigDecimal quantity,
        String unit,
        Instant occurredAt
) {

    public UsageEvent {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(callId, "callId");
        Objects.requireNonNull(component, "component");
        Objects.requireNonNull(quantity, "quantity");
        Objects.requireNonNull(unit, "unit");
        Objects.requireNonNull(occurredAt, "occurredAt");
        if (quantity.signum() < 0) {
            throw new IllegalArgumentException("Usage quantity cannot be negative: " + quantity);
        }
    }

    /** Convenience for the common case: a duration-based component metered in minutes. */
    public static UsageEvent minutes(
            String tenantId, String callId, UsageComponent component, BigDecimal minutes, Instant occurredAt
    ) {
        return new UsageEvent(tenantId, callId, component, minutes, "min", occurredAt);
    }
}
