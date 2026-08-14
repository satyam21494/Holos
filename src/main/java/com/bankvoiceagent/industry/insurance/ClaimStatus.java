package com.bankvoiceagent.industry.insurance;

import java.time.LocalDate;

/**
 * @param stage        provider's own stage label, spoken back verbatim rather than reinterpreted
 * @param adjusterAssigned whether a human adjuster is on the claim
 */
public record ClaimStatus(
        String claimReference,
        String stage,
        boolean adjusterAssigned,
        LocalDate updatedOn
) {
}
