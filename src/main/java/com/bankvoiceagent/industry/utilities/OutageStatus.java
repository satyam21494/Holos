package com.bankvoiceagent.industry.utilities;

import java.time.Instant;

/**
 * @param known           whether the provider already knows about an outage here
 * @param caseReference   provider's outage case id, when known
 * @param estimatedRestore best estimate, or null when the provider has not given one
 */
public record OutageStatus(
        boolean known,
        String caseReference,
        Instant estimatedRestore,
        String summary
) {

    public static OutageStatus none() {
        return new OutageStatus(false, null, null, "No outage is currently reported for this address.");
    }
}
