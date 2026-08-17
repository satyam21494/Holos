package com.holos.provider.sms;

import com.holos.tenant.market.MarketProfile;
import com.holos.tenant.market.TenantMarketProfileProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * The real {@link SmsProviderPort}: Exotel for an {@link MarketProfile#INDIA} tenant, Twilio for a
 * {@link MarketProfile#GLOBAL} one — same tenant record, same port, same code, exactly the
 * {@code docs/technology-stack.md} "India-first with a Global path built in" shape
 * {@link MarketProfile}'s own javadoc already states. This is the first real consumer of
 * {@link TenantMarketProfileProvider}, which existed since Stage 0 but had nothing routing through
 * it yet.
 *
 * <p>Disabled by default like every other real provider integration in this codebase
 * ({@code MockSmsProviderPort} is the {@code matchIfMissing} default) — opt in with
 * {@code agent.provider.sms=market-routed} once real Exotel and/or Twilio credentials are
 * configured.
 */
@Component
@ConditionalOnProperty(name = "agent.provider.sms", havingValue = "market-routed")
public class MarketRoutedSmsProviderPort implements SmsProviderPort {

    private final ExotelSmsClient exotelSmsClient;
    private final TwilioSmsClient twilioSmsClient;
    private final TenantMarketProfileProvider marketProfileProvider;

    public MarketRoutedSmsProviderPort(
            ExotelSmsClient exotelSmsClient,
            TwilioSmsClient twilioSmsClient,
            TenantMarketProfileProvider marketProfileProvider
    ) {
        this.exotelSmsClient = exotelSmsClient;
        this.twilioSmsClient = twilioSmsClient;
        this.marketProfileProvider = marketProfileProvider;
    }

    @Override
    public void send(SmsMessage message) {
        MarketProfile market = marketProfileProvider.marketProfileFor(message.tenantId());
        switch (market) {
            case INDIA -> exotelSmsClient.send(message);
            case GLOBAL -> twilioSmsClient.send(message);
        }
    }
}
