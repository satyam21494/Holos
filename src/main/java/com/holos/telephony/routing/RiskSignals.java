package com.holos.telephony.routing;

import jakarta.validation.constraints.Min;

/** Signals supplied by the call admission layer; the policy service turns them into a bounded score. */
public record RiskSignals(
        @Min(0) int attemptsLastHour,
        @Min(0) int failuresLastHour,
        boolean highRiskPrefix,
        boolean callerIdMismatch,
        boolean onDncRegistry,
        boolean velocityExceeded
) {
    public static RiskSignals clean() {
        return new RiskSignals(0, 0, false, false, false, false);
    }
}
