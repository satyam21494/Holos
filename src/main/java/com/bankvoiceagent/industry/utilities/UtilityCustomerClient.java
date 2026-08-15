package com.bankvoiceagent.industry.utilities;

import java.util.Optional;

/**
 * Customer information system boundary: accounts, service points, meters, and readings.
 *
 * <p>Split from {@link UtilityOutageClient} because real utilities split them. Oracle's Customer
 * Cloud Service documents accounts, persons, premises, service points, bills and cases, but has no
 * outage or field-activity endpoints at all — outage management is a separate product (Network
 * Management System). A single combined port implied an integration shape that does not exist.
 */
public interface UtilityCustomerClient {

    Optional<UtilityAccount> findAccount(String tenantId, String customerReference);

    Optional<MeterReading> lastReading(String tenantId, String meterId);

    /**
     * The account's current bill, if one has been issued.
     *
     * <p>Empty means no bill exists yet — a distinct answer from a zero balance, and the workflow
     * must not conflate them.
     */
    Optional<UtilityBill> currentBill(String tenantId, String accountReference);

    String submitReading(String tenantId, String meterId, long readingValue);

    String providerName();
}
