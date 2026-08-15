package com.bankvoiceagent.industry.insurance;

import java.time.LocalDate;

public record PolicySummary(
        String policyId,
        String policyNumberMasked,
        String productName,
        boolean active,
        LocalDate coverageEndsOn
) {
}
