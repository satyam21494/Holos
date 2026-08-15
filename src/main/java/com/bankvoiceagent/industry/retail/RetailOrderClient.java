package com.bankvoiceagent.industry.retail;

import java.util.Optional;

/** Commerce platform boundary for order status and returns. */
public interface RetailOrderClient {

    Optional<RetailOrder> findOrder(String tenantId, String customerReference, String orderReference);

    /** Opens a return; returns the platform's return reference. */
    String requestReturn(String tenantId, String orderReference, String reason);

    String providerName();
}
