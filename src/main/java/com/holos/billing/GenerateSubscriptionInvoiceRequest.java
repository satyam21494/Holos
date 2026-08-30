package com.holos.billing;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** Unlike {@link GenerateInvoiceRequest}, there is no {@code amountPaise} field here on purpose —
 * see {@link BillingInvoiceService#generateSubscriptionInvoice}. The amount for a real subscription
 * period is always the tenant's own current plan's rate-card price, never a value a caller could
 * get wrong or a plan the tenant isn't actually on. Use {@code POST /billing/invoices} directly
 * (with an explicit amount) for anything that isn't a plain monthly subscription charge — a custom
 * ENTERPRISE quote, a credit, a correction. */
public record GenerateSubscriptionInvoiceRequest(@NotNull Instant periodStart, @NotNull Instant periodEnd) {
}
