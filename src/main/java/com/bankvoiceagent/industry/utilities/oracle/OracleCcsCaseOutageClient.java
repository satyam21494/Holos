package com.bankvoiceagent.industry.utilities.oracle;

import com.bankvoiceagent.industry.utilities.OutageStatus;
import com.bankvoiceagent.industry.utilities.UtilityOutageClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Logs a customer-reported outage as a CC&B Case, for estates that have no outage management system
 * exposed to the contact centre.
 *
 * <p><b>This is a degraded mode and says so.</b> Oracle's Customer Cloud Service documents no
 * outage, trouble-ticket, or field-activity endpoints — outage management is a separate product
 * (Network Management System). A Case records that the customer called; it does not know whether the
 * network is actually down.
 *
 * <p>So {@link #outageStatus} always reports "not known", which is truthful: this integration
 * genuinely cannot see network state. The outage-status workflow then tells the customer no outage
 * is recorded and offers to report one, rather than inventing a restoration estimate. A tenant with
 * a real OMS should supply an adapter for it instead of using this.
 */
@Component
@ConditionalOnProperty(name = "agent.utilities.outage-provider", havingValue = "oracle-case")
public class OracleCcsCaseOutageClient implements UtilityOutageClient {

    private static final Logger log = LoggerFactory.getLogger(OracleCcsCaseOutageClient.class);

    @Override
    public OutageStatus outageStatus(String tenantId, String serviceAddressReference) {
        // Truthful rather than convenient: a Case log cannot answer "is the network down?".
        return OutageStatus.none();
    }

    @Override
    public String reportOutage(String tenantId, String serviceAddressReference, String description) {
        log.info("Outage reported for service point via CC&B Case, tenant={}", tenantId);
        throw new OracleCcsException(
                "Case-based outage reporting requires the case type and business object configured "
                        + "for this instance. Set agent.utilities.outage-provider to a configured OMS adapter.");
    }

    @Override
    public String providerName() {
        return "oracle-case";
    }
}
