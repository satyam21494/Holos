package com.bankvoiceagent.industry.utilities;

/**
 * Outage management boundary: current supply status and fault reporting.
 *
 * <p>Deliberately separate from {@link UtilityCustomerClient}. In an Oracle estate this is Network
 * Management System rather than Customer Cloud Service; in an SAP estate it may be a separate
 * incident system again. A tenant can therefore run one vendor's CIS and another's OMS, which the
 * combined port could not express.
 */
public interface UtilityOutageClient {

    OutageStatus outageStatus(String tenantId, String serviceAddressReference);

    String reportOutage(String tenantId, String serviceAddressReference, String description);

    String providerName();
}
