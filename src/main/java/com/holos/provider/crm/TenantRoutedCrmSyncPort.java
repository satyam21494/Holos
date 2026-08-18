package com.holos.provider.crm;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * The real {@link CrmSyncPort}: dispatches to whichever CRM the tenant has connected
 * ({@link CrmConnection}), unlike SMS/WhatsApp's market-routed ports — which CRM a tenant uses is
 * their own choice, not something derivable from {@code TenantMarketProfile}.
 *
 * <p>Disabled by default like every other real provider integration in this codebase
 * ({@code MockCrmSyncPort} is the {@code matchIfMissing} default) — opt in with
 * {@code agent.provider.crm=tenant-routed} once tenants have real connections configured via
 * {@code CrmConnectionController}.
 */
@Component
@ConditionalOnProperty(name = "agent.provider.crm", havingValue = "tenant-routed")
public class TenantRoutedCrmSyncPort implements CrmSyncPort {

    private final CrmConnectionRepository connectionRepository;
    private final ZohoCrmClient zohoCrmClient;
    private final LeadSquaredCrmClient leadSquaredCrmClient;
    private final HubSpotCrmClient hubSpotCrmClient;
    private final SalesforceCrmClient salesforceCrmClient;

    public TenantRoutedCrmSyncPort(
            CrmConnectionRepository connectionRepository,
            ZohoCrmClient zohoCrmClient,
            LeadSquaredCrmClient leadSquaredCrmClient,
            HubSpotCrmClient hubSpotCrmClient,
            SalesforceCrmClient salesforceCrmClient
    ) {
        this.connectionRepository = connectionRepository;
        this.zohoCrmClient = zohoCrmClient;
        this.leadSquaredCrmClient = leadSquaredCrmClient;
        this.hubSpotCrmClient = hubSpotCrmClient;
        this.salesforceCrmClient = salesforceCrmClient;
    }

    @Override
    public void syncInteraction(CrmInteraction interaction) {
        CrmConnection connection = connectionRepository.findByTenantIdAndEnabledTrue(interaction.tenantId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "No enabled CRM connection for tenant: " + interaction.tenantId()));

        switch (connection.getProvider()) {
            case ZOHO -> zohoCrmClient.sync(connection, interaction);
            case LEADSQUARED -> leadSquaredCrmClient.sync(connection, interaction);
            case HUBSPOT -> hubSpotCrmClient.sync(connection, interaction);
            case SALESFORCE -> salesforceCrmClient.sync(connection, interaction);
        }
    }
}
