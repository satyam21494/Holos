package com.bankvoiceagent.industry.retail;

import java.time.LocalDate;

/**
 * An order, shaped on the Shopify Admin API Order object: the pair of independent status fields is
 * the part that matters, because "paid" and "shipped" are different questions and a customer asking
 * "where is my order" usually means the second.
 */
public record RetailOrder(
        String orderReference,
        FinancialStatus financialStatus,
        FulfillmentStatus fulfillmentStatus,
        LocalDate placedOn,
        LocalDate estimatedDelivery,
        String trackingReference,
        boolean returnWindowOpen
) {
}
