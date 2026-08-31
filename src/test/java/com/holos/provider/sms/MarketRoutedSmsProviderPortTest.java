package com.holos.provider.sms;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.provider.telephony.TenantTelephonyCredentialResolver;
import com.holos.tenant.market.MarketProfile;
import com.holos.tenant.market.TenantMarketProfileProvider;
import org.junit.jupiter.api.Test;

class MarketRoutedSmsProviderPortTest {

    @Test
    void routesAnIndiaTenantThroughTheHolosGatewayWhenNoKaleyraConnected() {
        HolosGatewaySmsClient holosGatewaySmsClient = mock(HolosGatewaySmsClient.class);
        KaleyraSmsClient kaleyraSmsClient = mock(KaleyraSmsClient.class);
        TwilioSmsClient twilioSmsClient = mock(TwilioSmsClient.class);
        TenantMarketProfileProvider marketProfileProvider = mock(TenantMarketProfileProvider.class);
        TenantTelephonyCredentialResolver credentialResolver = mock(TenantTelephonyCredentialResolver.class);
        when(marketProfileProvider.marketProfileFor("torrent-power")).thenReturn(MarketProfile.INDIA);
        when(credentialResolver.hasKaleyraConnected("torrent-power")).thenReturn(false);
        MarketRoutedSmsProviderPort port = new MarketRoutedSmsProviderPort(
                holosGatewaySmsClient, kaleyraSmsClient, twilioSmsClient, marketProfileProvider, credentialResolver);
        SmsMessage message = new SmsMessage("torrent-power", "+919000000000", "Your OTP is 123456");

        port.send(message);

        verify(holosGatewaySmsClient).send(message);
        verify(kaleyraSmsClient, never()).send(any());
        verify(twilioSmsClient, never()).send(any());
    }

    @Test
    void routesAnIndiaTenantThroughKaleyraWhenConnected() {
        HolosGatewaySmsClient holosGatewaySmsClient = mock(HolosGatewaySmsClient.class);
        KaleyraSmsClient kaleyraSmsClient = mock(KaleyraSmsClient.class);
        TwilioSmsClient twilioSmsClient = mock(TwilioSmsClient.class);
        TenantMarketProfileProvider marketProfileProvider = mock(TenantMarketProfileProvider.class);
        TenantTelephonyCredentialResolver credentialResolver = mock(TenantTelephonyCredentialResolver.class);
        when(marketProfileProvider.marketProfileFor("torrent-power")).thenReturn(MarketProfile.INDIA);
        when(credentialResolver.hasKaleyraConnected("torrent-power")).thenReturn(true);
        MarketRoutedSmsProviderPort port = new MarketRoutedSmsProviderPort(
                holosGatewaySmsClient, kaleyraSmsClient, twilioSmsClient, marketProfileProvider, credentialResolver);
        SmsMessage message = new SmsMessage("torrent-power", "+919000000000", "Your OTP is 123456");

        port.send(message);

        verify(kaleyraSmsClient).send(message);
        verify(holosGatewaySmsClient, never()).send(any());
        verify(twilioSmsClient, never()).send(any());
    }

    @Test
    void routesAGlobalTenantThroughTwilio() {
        HolosGatewaySmsClient holosGatewaySmsClient = mock(HolosGatewaySmsClient.class);
        KaleyraSmsClient kaleyraSmsClient = mock(KaleyraSmsClient.class);
        TwilioSmsClient twilioSmsClient = mock(TwilioSmsClient.class);
        TenantMarketProfileProvider marketProfileProvider = mock(TenantMarketProfileProvider.class);
        TenantTelephonyCredentialResolver credentialResolver = mock(TenantTelephonyCredentialResolver.class);
        when(marketProfileProvider.marketProfileFor("acme-global")).thenReturn(MarketProfile.GLOBAL);
        MarketRoutedSmsProviderPort port = new MarketRoutedSmsProviderPort(
                holosGatewaySmsClient, kaleyraSmsClient, twilioSmsClient, marketProfileProvider, credentialResolver);
        SmsMessage message = new SmsMessage("acme-global", "+15550002222", "Your OTP is 123456");

        port.send(message);

        verify(twilioSmsClient).send(message);
        verify(holosGatewaySmsClient, never()).send(any());
        verify(kaleyraSmsClient, never()).send(any());
    }
}
