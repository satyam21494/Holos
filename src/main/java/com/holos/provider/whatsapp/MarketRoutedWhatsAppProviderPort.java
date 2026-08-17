package com.holos.provider.whatsapp;

import com.holos.tenant.market.MarketProfile;
import com.holos.tenant.market.TenantMarketProfileProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * The real {@link WhatsAppProviderPort}: Gupshup (official BSP) for an
 * {@link MarketProfile#INDIA} tenant, Twilio's WhatsApp Business API for a
 * {@link MarketProfile#GLOBAL} one — the same {@link
 * com.holos.provider.sms.MarketRoutedSmsProviderPort} shape this codebase already established for
 * SMS, routed by the same {@link TenantMarketProfileProvider}.
 *
 * <p>Disabled by default like every other real provider integration in this codebase
 * ({@code MockWhatsAppProviderPort} is the {@code matchIfMissing} default) — opt in with
 * {@code agent.provider.whatsapp=market-routed} once real Gupshup and/or Twilio credentials are
 * configured.
 */
@Component
@ConditionalOnProperty(name = "agent.provider.whatsapp", havingValue = "market-routed")
public class MarketRoutedWhatsAppProviderPort implements WhatsAppProviderPort {

    private final GupshupWhatsAppClient gupshupWhatsAppClient;
    private final TwilioWhatsAppClient twilioWhatsAppClient;
    private final TenantMarketProfileProvider marketProfileProvider;

    public MarketRoutedWhatsAppProviderPort(
            GupshupWhatsAppClient gupshupWhatsAppClient,
            TwilioWhatsAppClient twilioWhatsAppClient,
            TenantMarketProfileProvider marketProfileProvider
    ) {
        this.gupshupWhatsAppClient = gupshupWhatsAppClient;
        this.twilioWhatsAppClient = twilioWhatsAppClient;
        this.marketProfileProvider = marketProfileProvider;
    }

    @Override
    public void send(WhatsAppMessage message) {
        MarketProfile market = marketProfileProvider.marketProfileFor(message.tenantId());
        switch (market) {
            case INDIA -> gupshupWhatsAppClient.send(message);
            case GLOBAL -> twilioWhatsAppClient.send(message);
        }
    }
}
