package com.holos.provider.sms;

import com.holos.provider.telephony.TenantTelephonyCredentialResolver;
import com.holos.tenant.market.MarketProfile;
import com.holos.tenant.market.TenantMarketProfileProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * The real {@link SmsProviderPort}: Exotel or Kaleyra for an {@link MarketProfile#INDIA} tenant,
 * Twilio for a {@link MarketProfile#GLOBAL} one — same tenant record, same port, same code, exactly
 * the {@code docs/technology-stack.md} "India-first with a Global path built in" shape
 * {@link MarketProfile}'s own javadoc already states. This is the first real consumer of
 * {@link TenantMarketProfileProvider}, which existed since Stage 0 but had nothing routing through
 * it yet.
 *
 * <p>Which India vendor a given tenant uses is decided by
 * {@link TenantTelephonyCredentialResolver#hasKaleyraConnected}, not a static market-level switch:
 * "Keep Kaleyra for SMS/DLT with exotel" made both valid India options, chosen per tenant via
 * {@code TenantDltRegistrationService#activate}, not one replacing the other. A tenant with no
 * connected Kaleyra credential keeps going through Exotel exactly as before this change.
 *
 * <p>Disabled by default like every other real provider integration in this codebase
 * ({@code MockSmsProviderPort} is the {@code matchIfMissing} default) — opt in with
 * {@code agent.provider.sms=market-routed} once real Exotel/Kaleyra and/or Twilio credentials are
 * configured.
 */
@Component
@ConditionalOnProperty(name = "agent.provider.sms", havingValue = "market-routed")
public class MarketRoutedSmsProviderPort implements SmsProviderPort {

    private final ExotelSmsClient exotelSmsClient;
    private final KaleyraSmsClient kaleyraSmsClient;
    private final TwilioSmsClient twilioSmsClient;
    private final TenantMarketProfileProvider marketProfileProvider;
    private final TenantTelephonyCredentialResolver credentialResolver;

    public MarketRoutedSmsProviderPort(
            ExotelSmsClient exotelSmsClient,
            KaleyraSmsClient kaleyraSmsClient,
            TwilioSmsClient twilioSmsClient,
            TenantMarketProfileProvider marketProfileProvider,
            TenantTelephonyCredentialResolver credentialResolver
    ) {
        this.exotelSmsClient = exotelSmsClient;
        this.kaleyraSmsClient = kaleyraSmsClient;
        this.twilioSmsClient = twilioSmsClient;
        this.marketProfileProvider = marketProfileProvider;
        this.credentialResolver = credentialResolver;
    }

    @Override
    public void send(SmsMessage message) {
        MarketProfile market = marketProfileProvider.marketProfileFor(message.tenantId());
        switch (market) {
            case INDIA -> {
                if (credentialResolver.hasKaleyraConnected(message.tenantId())) {
                    kaleyraSmsClient.send(message);
                } else {
                    exotelSmsClient.send(message);
                }
            }
            case GLOBAL -> twilioSmsClient.send(message);
        }
    }

    @Override
    public SmsSendResult sendWithResult(SmsMessage message) {
        MarketProfile market = marketProfileProvider.marketProfileFor(message.tenantId());
        switch (market) {
            case INDIA -> {
                if (credentialResolver.hasKaleyraConnected(message.tenantId())) {
                    return kaleyraSmsClient.sendWithResult(message);
                } else {
                    return exotelSmsClient.sendWithResult(message);
                }
            }
            case GLOBAL -> { return twilioSmsClient.sendWithResult(message); }
        }
        return new SmsSendResult(null, "ACCEPTED");
    }
}
