package com.holos.billing;

/** Published by {@link BillingInvoiceService} once a real invoice is saved with status {@code
 * ISSUED} -- carries only the id, not the entity itself, so {@link BillingInvoiceNotificationService}
 * re-fetches a fresh, definitely-committed copy rather than risking a detached-entity read across
 * the transaction boundary {@code AFTER_COMMIT} implies. */
public record InvoiceIssuedEvent(Long invoiceId, String tenantId) {
}
