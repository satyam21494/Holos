package com.holos.billing;

import java.time.Instant;

/** One entry in a tenant's unified billing history — see {@link BillingTimelineService}.
 * {@code detail} is the same response DTO the entry's own resource endpoint already returns
 * ({@link BillingPlanChangeResponse}, {@link BillingPaymentEventResponse}, {@link
 * BillingInvoiceResponse}, {@link BillingOverageResponse}, or {@link BillingRefundResponse}) — one
 * fewer shape for a client to learn, not a new one. */
public record BillingTimelineEntry(BillingTimelineEntryType type, Instant occurredAt, String summary, Object detail) {
}
