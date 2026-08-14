package com.bankvoiceagent.industry.retail;

/**
 * Order fulfilment state, using Shopify's {@code OrderDisplayFulfillmentStatus} vocabulary rather
 * than an invented one, so an adapter over a real commerce platform maps values directly.
 *
 * @see <a href="https://shopify.dev/docs/api/admin-graphql/latest/enums/OrderDisplayFulfillmentStatus">Shopify OrderDisplayFulfillmentStatus</a>
 */
public enum FulfillmentStatus {
    OPEN,
    IN_PROGRESS,
    PARTIALLY_FULFILLED,
    PENDING_FULFILLMENT,
    ON_HOLD,
    FULFILLED,
    RESTOCKED;

    public boolean shipped() {
        return this == FULFILLED || this == PARTIALLY_FULFILLED;
    }
}
