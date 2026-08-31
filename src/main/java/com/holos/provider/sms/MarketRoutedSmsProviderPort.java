package com.holos.provider.sms;

import com.holos.provider.telephony.TenantTelephonyCredentialResolver;
import com.holos.tenant.market.MarketProfile;
import com.holos.tenant.market.TenantMarketProfileProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * The real {@link SmsProviderPort}: Holos's own in-house gateway or Kaleyra for an
 * {@link MarketProfile#INDIA} tenant, Twilio for a {@link MarketProfile#GLOBAL} one — same tenant
 * record, same port, same code, exactly the {@code docs/technology-stack.md} "India-first with a
 * Global path built in" shape {@link MarketProfile}'s own javadoc already states. This is the
 * first real consumer of {@link TenantMarketProfileProvider}, which existed since Stage 0 but had
 * nothing routing through it yet.
 *
 * <p>Which India vendor a given tenant uses is decided by
 * {@link TenantTelephonyCredentialResolver#hasKaleyraConnected}, not a static market-level switch:
 * "Keep Kaleyra for SMS/DLT with exotel" made Kaleyra a valid India option alongside the default,
 * chosen per tenant via {@code TenantDltRegistrationService#activate}. The default itself moved
 * from Exotel to {@link HolosGatewaySmsClient} per an explicit decision to run India SMS through
 * Holos's own in-house gateway rather than a third-party vendor — {@link ExotelSmsClient} stays in
 * the codebase, wired but no longer reachable through this router, the same "dormant, recoverable,
 * not deleted" treatment A7 gave the old ICICI adapter.
 *
 * <p>Disabled by default like every other real provider integration in this codebase
 * ({@code MockSmsProviderPort} is the {@code matchIfMissing} default) — opt in with
 * {@code agent.provider.sms=market-routed} once real Holos-gateway/Kaleyra and/or Twilio
 * credentials are configured.
 */
@Component
@ConditionalOnProperty(name = "agent.provider.sms", havingValue = "market-routed")
public class MarketRoutedSmsProviderPort implements SmsProviderPort {

    private final HolosGatewaySmsClient holosGatewaySmsClient;
    private final KaleyraSmsClient kaleyraSmsClient;
    private final TwilioSmsClient twilioSmsClient;
    private final TenantMarketProfileProvider marketProfileProvider;
    private final TenantTelephonyCredentialResolver credentialResolver;

    public MarketRoutedSmsProviderPort(
            HolosGatewaySmsClient holosGatewaySmsClient,
            KaleyraSmsClient kaleyraSmsClient,
            TwilioSmsClient twilioSmsClient,
            TenantMarketProfileProvider marketProfileProvider,
            TenantTelephonyCredentialResolver credentialResolver
    ) {
        this.holosGatewaySmsClient = holosGatewaySmsClient;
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
                    holosGatewaySmsClient.send(message);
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
                    return holosGatewaySmsClient.sendWithResult(message);
                }
            }
            case GLOBAL -> { return twilioSmsClient.sendWithResult(message); }
        }
        return new SmsSendResult(null, "ACCEPTED");
    }
}
