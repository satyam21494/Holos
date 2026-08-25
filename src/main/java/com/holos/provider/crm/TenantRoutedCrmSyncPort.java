package com.holos.provider.crm;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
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
    private final ZendeskCrmClient zendeskCrmClient;
    private final FreshdeskCrmClient freshdeskCrmClient;

    @Autowired
    public TenantRoutedCrmSyncPort(
            CrmConnectionRepository connectionRepository,
            ZohoCrmClient zohoCrmClient,
            LeadSquaredCrmClient leadSquaredCrmClient,
            HubSpotCrmClient hubSpotCrmClient,
            SalesforceCrmClient salesforceCrmClient,
            ZendeskCrmClient zendeskCrmClient,
            FreshdeskCrmClient freshdeskCrmClient
    ) {
        this.connectionRepository = connectionRepository;
        this.zohoCrmClient = zohoCrmClient;
        this.leadSquaredCrmClient = leadSquaredCrmClient;
        this.hubSpotCrmClient = hubSpotCrmClient;
        this.salesforceCrmClient = salesforceCrmClient;
        this.zendeskCrmClient = zendeskCrmClient;
        this.freshdeskCrmClient = freshdeskCrmClient;
    }

    /** Compatibility constructor for provider-routing unit tests that predate the support desk adapters. */
    public TenantRoutedCrmSyncPort(
            CrmConnectionRepository connectionRepository,
            ZohoCrmClient zohoCrmClient,
            LeadSquaredCrmClient leadSquaredCrmClient,
            HubSpotCrmClient hubSpotCrmClient,
            SalesforceCrmClient salesforceCrmClient
    ) {
        this(connectionRepository, zohoCrmClient, leadSquaredCrmClient, hubSpotCrmClient,
                salesforceCrmClient, null, null);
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
            case ZENDESK -> requireZendesk().sync(connection, interaction);
            case FRESHDESK -> requireFreshdesk().sync(connection, interaction);
        }
    }

    private ZendeskCrmClient requireZendesk() {
        if (zendeskCrmClient == null) {
            throw new IllegalStateException("Zendesk CRM client is not configured");
        }
        return zendeskCrmClient;
    }

    private FreshdeskCrmClient requireFreshdesk() {
        if (freshdeskCrmClient == null) {
            throw new IllegalStateException("Freshdesk CRM client is not configured");
        }
        return freshdeskCrmClient;
    }
}
