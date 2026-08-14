package com.bankvoiceagent.industry.retail;

/**
 * Payment state, using Shopify's {@code OrderDisplayFinancialStatus} vocabulary.
 *
 * @see <a href="https://shopify.dev/docs/api/admin-graphql/latest/enums/orderdisplayfinancialstatus">Shopify OrderDisplayFinancialStatus</a>
 */
public enum FinancialStatus {
    PENDING,
    AUTHORIZED,
    PARTIALLY_PAID,
    PAID,
    PARTIALLY_REFUNDED,
    REFUNDED,
    VOIDED
}
