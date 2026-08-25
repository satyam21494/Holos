package com.holos.provider.crm;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TenantRoutedCrmSyncPortTest {

    @Test
    void routesAZohoConnectionToTheZohoClientOnly() {
        CrmConnectionRepository connectionRepository = mock(CrmConnectionRepository.class);
        ZohoCrmClient zohoCrmClient = mock(ZohoCrmClient.class);
        LeadSquaredCrmClient leadSquaredCrmClient = mock(LeadSquaredCrmClient.class);
        HubSpotCrmClient hubSpotCrmClient = mock(HubSpotCrmClient.class);
        SalesforceCrmClient salesforceCrmClient = mock(SalesforceCrmClient.class);
        CrmConnection connection = new CrmConnection("acme-bank", CrmProvider.ZOHO, "token", null, "https://zohoapis.in");
        when(connectionRepository.findByTenantIdAndEnabledTrue("acme-bank")).thenReturn(Optional.of(connection));
        TenantRoutedCrmSyncPort port = new TenantRoutedCrmSyncPort(
                connectionRepository, zohoCrmClient, leadSquaredCrmClient, hubSpotCrmClient, salesforceCrmClient);
        CrmInteraction interaction = new CrmInteraction("acme-bank", "+919000000000", "Priya", "summary", Instant.now());

        port.syncInteraction(interaction);

        verify(zohoCrmClient).sync(connection, interaction);
        verify(leadSquaredCrmClient, never()).sync(any(), any());
        verify(hubSpotCrmClient, never()).sync(any(), any());
        verify(salesforceCrmClient, never()).sync(any(), any());
    }

    @Test
    void routesALeadSquaredConnectionToTheLeadSquaredClientOnly() {
        CrmConnectionRepository connectionRepository = mock(CrmConnectionRepository.class);
        ZohoCrmClient zohoCrmClient = mock(ZohoCrmClient.class);
        LeadSquaredCrmClient leadSquaredCrmClient = mock(LeadSquaredCrmClient.class);
        HubSpotCrmClient hubSpotCrmClient = mock(HubSpotCrmClient.class);
        SalesforceCrmClient salesforceCrmClient = mock(SalesforceCrmClient.class);
        CrmConnection connection = new CrmConnection(
                "acme-bank", CrmProvider.LEADSQUARED, "key", "secret", "https://api-in21.leadsquared.com");
        when(connectionRepository.findByTenantIdAndEnabledTrue("acme-bank")).thenReturn(Optional.of(connection));
        TenantRoutedCrmSyncPort port = new TenantRoutedCrmSyncPort(
                connectionRepository, zohoCrmClient, leadSquaredCrmClient, hubSpotCrmClient, salesforceCrmClient);
        CrmInteraction interaction = new CrmInteraction("acme-bank", "+919000000000", "Priya", "summary", Instant.now());

        port.syncInteraction(interaction);

        verify(leadSquaredCrmClient).sync(connection, interaction);
        verify(zohoCrmClient, never()).sync(any(), any());
    }

    @Test
    void routesAHubSpotConnectionToTheHubSpotClientOnly() {
        CrmConnectionRepository connectionRepository = mock(CrmConnectionRepository.class);
        ZohoCrmClient zohoCrmClient = mock(ZohoCrmClient.class);
        LeadSquaredCrmClient leadSquaredCrmClient = mock(LeadSquaredCrmClient.class);
        HubSpotCrmClient hubSpotCrmClient = mock(HubSpotCrmClient.class);
        SalesforceCrmClient salesforceCrmClient = mock(SalesforceCrmClient.class);
        CrmConnection connection = new CrmConnection("acme-global", CrmProvider.HUBSPOT, "token", null, null);
        when(connectionRepository.findByTenantIdAndEnabledTrue("acme-global")).thenReturn(Optional.of(connection));
        TenantRoutedCrmSyncPort port = new TenantRoutedCrmSyncPort(
                connectionRepository, zohoCrmClient, leadSquaredCrmClient, hubSpotCrmClient, salesforceCrmClient);
        CrmInteraction interaction = new CrmInteraction("acme-global", "+15550002222", "Jordan", "summary", Instant.now());

        port.syncInteraction(interaction);

        verify(hubSpotCrmClient).sync(connection, interaction);
        verify(salesforceCrmClient, never()).sync(any(), any());
    }

    @Test
    void routesASalesforceConnectionToTheSalesforceClientOnly() {
        CrmConnectionRepository connectionRepository = mock(CrmConnectionRepository.class);
        ZohoCrmClient zohoCrmClient = mock(ZohoCrmClient.class);
        LeadSquaredCrmClient leadSquaredCrmClient = mock(LeadSquaredCrmClient.class);
        HubSpotCrmClient hubSpotCrmClient = mock(HubSpotCrmClient.class);
        SalesforceCrmClient salesforceCrmClient = mock(SalesforceCrmClient.class);
        CrmConnection connection = new CrmConnection(
                "acme-global", CrmProvider.SALESFORCE, "token", "Phone_Number__c", "https://acme.my.salesforce.com");
        when(connectionRepository.findByTenantIdAndEnabledTrue("acme-global")).thenReturn(Optional.of(connection));
        TenantRoutedCrmSyncPort port = new TenantRoutedCrmSyncPort(
                connectionRepository, zohoCrmClient, leadSquaredCrmClient, hubSpotCrmClient, salesforceCrmClient);
        CrmInteraction interaction = new CrmInteraction("acme-global", "+15550002222", "Jordan", "summary", Instant.now());

        port.syncInteraction(interaction);

        verify(salesforceCrmClient).sync(connection, interaction);
        verify(hubSpotCrmClient, never()).sync(any(), any());
    }

    @Test
    void routesAZendeskConnectionToTheZendeskClientOnly() {
        CrmConnectionRepository connectionRepository = mock(CrmConnectionRepository.class);
        ZendeskCrmClient zendeskCrmClient = mock(ZendeskCrmClient.class);
        FreshdeskCrmClient freshdeskCrmClient = mock(FreshdeskCrmClient.class);
        CrmConnection connection = new CrmConnection(
                "acme-support", CrmProvider.ZENDESK, "token", null, "https://acme.zendesk.com");
        when(connectionRepository.findByTenantIdAndEnabledTrue("acme-support")).thenReturn(Optional.of(connection));
        TenantRoutedCrmSyncPort port = new TenantRoutedCrmSyncPort(
                connectionRepository, mock(ZohoCrmClient.class), mock(LeadSquaredCrmClient.class),
                mock(HubSpotCrmClient.class), mock(SalesforceCrmClient.class), zendeskCrmClient, freshdeskCrmClient);
        CrmInteraction interaction = new CrmInteraction("acme-support", "+15550002222", "Jordan", "summary", Instant.now());

        port.syncInteraction(interaction);

        verify(zendeskCrmClient).sync(connection, interaction);
        verify(freshdeskCrmClient, never()).sync(any(), any());
    }

    @Test
    void routesAFreshdeskConnectionToTheFreshdeskClientOnly() {
        CrmConnectionRepository connectionRepository = mock(CrmConnectionRepository.class);
        ZendeskCrmClient zendeskCrmClient = mock(ZendeskCrmClient.class);
        FreshdeskCrmClient freshdeskCrmClient = mock(FreshdeskCrmClient.class);
        CrmConnection connection = new CrmConnection(
                "acme-support", CrmProvider.FRESHDESK, "key", null, "https://acme.freshdesk.com");
        when(connectionRepository.findByTenantIdAndEnabledTrue("acme-support")).thenReturn(Optional.of(connection));
        TenantRoutedCrmSyncPort port = new TenantRoutedCrmSyncPort(
                connectionRepository, mock(ZohoCrmClient.class), mock(LeadSquaredCrmClient.class),
                mock(HubSpotCrmClient.class), mock(SalesforceCrmClient.class), zendeskCrmClient, freshdeskCrmClient);
        CrmInteraction interaction = new CrmInteraction("acme-support", "+15550002222", "Jordan", "summary", Instant.now());

        port.syncInteraction(interaction);

        verify(freshdeskCrmClient).sync(connection, interaction);
        verify(zendeskCrmClient, never()).sync(any(), any());
    }

    @Test
    void aZendeskConnectionWithoutTheClientConfiguredFailsClearlyRatherThanNullPointering() {
        CrmConnectionRepository connectionRepository = mock(CrmConnectionRepository.class);
        CrmConnection connection = new CrmConnection(
                "acme-support-nocfg", CrmProvider.ZENDESK, "token", null, "https://acme.zendesk.com");
        when(connectionRepository.findByTenantIdAndEnabledTrue("acme-support-nocfg")).thenReturn(Optional.of(connection));
        TenantRoutedCrmSyncPort port = new TenantRoutedCrmSyncPort(
                connectionRepository, mock(ZohoCrmClient.class), mock(LeadSquaredCrmClient.class),
                mock(HubSpotCrmClient.class), mock(SalesforceCrmClient.class));

        assertThatThrownBy(() -> port.syncInteraction(
                new CrmInteraction("acme-support-nocfg", "+15550002222", "Jordan", "summary", Instant.now())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Zendesk");
    }

    @Test
    void aTenantWithNoConnectionFailsWithARealErrorNotASilentNoOp() {
        CrmConnectionRepository connectionRepository = mock(CrmConnectionRepository.class);
        when(connectionRepository.findByTenantIdAndEnabledTrue("no-crm-tenant")).thenReturn(Optional.empty());
        TenantRoutedCrmSyncPort port = new TenantRoutedCrmSyncPort(
                connectionRepository, mock(ZohoCrmClient.class), mock(LeadSquaredCrmClient.class),
                mock(HubSpotCrmClient.class), mock(SalesforceCrmClient.class));

        assertThatThrownBy(() -> port.syncInteraction(
                new CrmInteraction("no-crm-tenant", "+15550002222", "Jordan", "summary", Instant.now())))
                .isInstanceOf(EntityNotFoundException.class);
    }
}
