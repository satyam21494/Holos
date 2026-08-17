package com.holos.sessions;

import com.holos.metering.UsageComponentTotal;
import java.util.List;

/**
 * Deliberately named "usage," not "cost" — see {@code UsageLedgerQueryService}'s own javadoc for
 * why: there is no price-per-component rate anywhere in this codebase, so this reports real summed
 * quantities per {@code UsageComponent}, never a fabricated currency figure.
 */
public record UsageBreakdownResponse(String sessionId, String tenantId, List<UsageComponentTotal> components) {

    public static UsageBreakdownResponse from(String tenantId, String sessionId, List<UsageComponentTotal> components) {
        return new UsageBreakdownResponse(sessionId, tenantId, components);
    }
}
