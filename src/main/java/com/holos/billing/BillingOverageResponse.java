package com.holos.billing;

import java.math.BigDecimal;
import java.time.Instant;

public record BillingOverageResponse(
        Long id,
        Instant periodStart,
        Instant periodEnd,
        BillingLimitMetric metric,
        BigDecimal quantity,
        BigDecimal quota,
        long amountPaise,
        BillingOverageStatus status,
        Instant createdAt,
        Instant resolvedAt,
        Long invoiceId
) {
    public static BillingOverageResponse from(BillingOverage overage) {
        return new BillingOverageResponse(overage.getId(), overage.getPeriodStart(), overage.getPeriodEnd(),
                overage.getMetric(), overage.getQuantity(), overage.getQuota(), overage.getAmountPaise(),
                overage.getStatus(), overage.getCreatedAt(), overage.getResolvedAt(), overage.getInvoiceId());
    }
}
