package com.holos.provider.crm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Default {@link CrmSyncPort}: logs rather than syncs. Real adapters (Zoho/LeadSquared for India,
 * HubSpot/Salesforce for Global) are Stage 8 work, selected per tenant via {@link CrmConnection}. */
@Component
@ConditionalOnProperty(name = "agent.provider.crm", havingValue = "mock", matchIfMissing = true)
public class MockCrmSyncPort implements CrmSyncPort {

    private static final Logger log = LoggerFactory.getLogger(MockCrmSyncPort.class);

    @Override
    public void syncInteraction(CrmInteraction interaction) {
        log.info(
                "CRM sync not sent (no provider configured) tenantId={} customer={} summaryLength={}",
                interaction.tenantId(), interaction.customerPhoneNumber(), interaction.summary().length()
        );
    }
}
