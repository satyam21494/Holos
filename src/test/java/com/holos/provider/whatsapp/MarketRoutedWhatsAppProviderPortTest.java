package com.holos.provider.whatsapp;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.tenant.market.MarketProfile;
import com.holos.tenant.market.TenantMarketProfileProvider;
import org.junit.jupiter.api.Test;

class MarketRoutedWhatsAppProviderPortTest {

    @Test
    void routesAnIndiaTenantThroughGupshup() {
        GupshupWhatsAppClient gupshupWhatsAppClient = mock(GupshupWhatsAppClient.class);
        TwilioWhatsAppClient twilioWhatsAppClient = mock(TwilioWhatsAppClient.class);
        TenantMarketProfileProvider marketProfileProvider = mock(TenantMarketProfileProvider.class);
        when(marketProfileProvider.marketProfileFor("torrent-power")).thenReturn(MarketProfile.INDIA);
        MarketRoutedWhatsAppProviderPort port = new MarketRoutedWhatsAppProviderPort(
                gupshupWhatsAppClient, twilioWhatsAppClient, marketProfileProvider);
        WhatsAppMessage message = new WhatsAppMessage("torrent-power", "+919000000000", "Your OTP is 123456");

        port.send(message);

        verify(gupshupWhatsAppClient).send(message);
        verify(twilioWhatsAppClient, never()).send(any());
    }

    @Test
    void routesAGlobalTenantThroughTwilio() {
        GupshupWhatsAppClient gupshupWhatsAppClient = mock(GupshupWhatsAppClient.class);
        TwilioWhatsAppClient twilioWhatsAppClient = mock(TwilioWhatsAppClient.class);
        TenantMarketProfileProvider marketProfileProvider = mock(TenantMarketProfileProvider.class);
        when(marketProfileProvider.marketProfileFor("acme-global")).thenReturn(MarketProfile.GLOBAL);
        MarketRoutedWhatsAppProviderPort port = new MarketRoutedWhatsAppProviderPort(
                gupshupWhatsAppClient, twilioWhatsAppClient, marketProfileProvider);
        WhatsAppMessage message = new WhatsAppMessage("acme-global", "+15550002222", "Your OTP is 123456");

        port.send(message);

        verify(twilioWhatsAppClient).send(message);
        verify(gupshupWhatsAppClient, never()).send(any());
    }
}
