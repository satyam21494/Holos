package com.bankvoiceagent.industry.utilities;

/**
 * Convenience interface for deployments where one system answers both customer and outage
 * questions — which is true of the in-memory adapter and of some smaller utilities running a
 * single vendor stack.
 *
 * <p>New adapters should implement {@link UtilityCustomerClient} or {@link UtilityOutageClient}
 * directly rather than this, because most real estates separate the two.
 */
public interface UtilityAccountClient extends UtilityCustomerClient, UtilityOutageClient {
}
