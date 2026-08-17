package com.holos.provider.sms;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.tenant.market.MarketProfile;
import com.holos.tenant.market.TenantMarketProfileProvider;
import org.junit.jupiter.api.Test;

class MarketRoutedSmsProviderPortTest {

    @Test
    void routesAnIndiaTenantThroughExotel() {
        ExotelSmsClient exotelSmsClient = mock(ExotelSmsClient.class);
        TwilioSmsClient twilioSmsClient = mock(TwilioSmsClient.class);
        TenantMarketProfileProvider marketProfileProvider = mock(TenantMarketProfileProvider.class);
        when(marketProfileProvider.marketProfileFor("torrent-power")).thenReturn(MarketProfile.INDIA);
        MarketRoutedSmsProviderPort port =
                new MarketRoutedSmsProviderPort(exotelSmsClient, twilioSmsClient, marketProfileProvider);
        SmsMessage message = new SmsMessage("torrent-power", "+919000000000", "Your OTP is 123456");

        port.send(message);

        verify(exotelSmsClient).send(message);
        verify(twilioSmsClient, never()).send(any());
    }

    @Test
    void routesAGlobalTenantThroughTwilio() {
        ExotelSmsClient exotelSmsClient = mock(ExotelSmsClient.class);
        TwilioSmsClient twilioSmsClient = mock(TwilioSmsClient.class);
        TenantMarketProfileProvider marketProfileProvider = mock(TenantMarketProfileProvider.class);
        when(marketProfileProvider.marketProfileFor("acme-global")).thenReturn(MarketProfile.GLOBAL);
        MarketRoutedSmsProviderPort port =
                new MarketRoutedSmsProviderPort(exotelSmsClient, twilioSmsClient, marketProfileProvider);
        SmsMessage message = new SmsMessage("acme-global", "+15550002222", "Your OTP is 123456");

        port.send(message);

        verify(twilioSmsClient).send(message);
        verify(exotelSmsClient, never()).send(any());
    }
}
