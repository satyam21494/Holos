package com.bankvoiceagent.industry.utilities;

import java.util.Optional;

/**
 * Utility business-system boundary: the customer information system for accounts and meters, and
 * the outage management system for supply status.
 *
 * <p>Modelled on the shape a real CIS/OMS exposes (account, service point, meter, reading, outage)
 * rather than one vendor's API, so an adapter for Oracle CC&B, SAP IS-U, or a CIM-shaped REST
 * service can implement it without the workflows changing.
 */
public interface UtilityAccountClient {

    Optional<UtilityAccount> findAccount(String tenantId, String customerReference);

    /** Most recent accepted meter reading, if there is one. */
    Optional<MeterReading> lastReading(String tenantId, String meterId);

    /** Submits a reading; returns the provider's confirmation reference. */
    String submitReading(String tenantId, String meterId, long readingValue);

    /** Current supply status for a service address. */
    OutageStatus outageStatus(String tenantId, String serviceAddressReference);

    /** Reports a new outage; returns the provider's case reference. */
    String reportOutage(String tenantId, String serviceAddressReference, String description);

    String providerName();
}
