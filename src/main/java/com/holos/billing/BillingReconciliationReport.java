package com.holos.billing;

import java.time.Instant;
import java.util.List;

public record BillingReconciliationReport(
        Instant generatedAt,
        Instant from,
        Instant to,
        int totalRazorpayPaymentsChecked,
        List<BillingReconciliationDiscrepancy> discrepancies
) {
}
