package com.holos.provider;

import com.holos.config.AgentProperties;
import com.holos.provider.sms.MarketRoutedSmsProviderPort;
import com.holos.provider.whatsapp.GupshupProperties;
import com.holos.provider.whatsapp.MarketRoutedWhatsAppProviderPort;
import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Refuses to start when a real, market-routed provider is selected but the credentials it will
 * dispatch to at runtime are blank — the same {@code TenantPolicyValidator}-style failure this
 * codebase's own rebuild plan named as deliberately deferred at Stage 0, since at that point only
 * one adapter (the mock) existed per port and there was nothing yet for a validator to catch beyond
 * what Spring's own config binding already guarantees. That's no longer true for SMS and WhatsApp:
 * {@link MarketRoutedSmsProviderPort}/{@link MarketRoutedWhatsAppProviderPort} each now dispatch to
 * two real vendor clients depending on a tenant's market, and neither client's credentials are
 * validated by Spring's binding — they're plain {@code String} fields defaulting to {@code ""},
 * so a blank one is only ever discovered the first time a real tenant's SMS/WhatsApp send actually
 * reaches that vendor and gets an auth failure back. Failing at boot instead means that discovery
 * happens once, at deploy time, not once per affected tenant in production.
 *
 * <p>{@code PaymentPort}/{@code SttProviderPort}/{@code TtsProviderPort} are deliberately not
 * covered here: each still has only the mock adapter, exactly the condition the rebuild plan's own
 * deferral was waiting on. This validator is the thing "whichever stage first registers a second
 * real adapter per port" refers to — extend it, don't duplicate it, the day one of those ports gains
 * its own second real adapter.
 *
 * <p>Detects whether market-routed mode is actually active by whether Spring actually constructed
 * {@link MarketRoutedSmsProviderPort}/{@link MarketRoutedWhatsAppProviderPort} (both
 * {@code @ConditionalOnProperty}-gated), not by re-reading the same property string those
 * annotations already gate on — so this check can never drift out of sync with the condition that
 * actually decides whether the real client is live.
 */
@Component
public class ProviderCredentialsValidator {

    private final Optional<MarketRoutedSmsProviderPort> marketRoutedSms;
    private final Optional<MarketRoutedWhatsAppProviderPort> marketRoutedWhatsApp;
    private final AgentProperties properties;
    private final GupshupProperties gupshupProperties;

    public ProviderCredentialsValidator(
            Optional<MarketRoutedSmsProviderPort> marketRoutedSms,
            Optional<MarketRoutedWhatsAppProviderPort> marketRoutedWhatsApp,
            AgentProperties properties,
            GupshupProperties gupshupProperties
    ) {
        this.marketRoutedSms = marketRoutedSms;
        this.marketRoutedWhatsApp = marketRoutedWhatsApp;
        this.properties = properties;
        this.gupshupProperties = gupshupProperties;
    }

    @PostConstruct
    void validate() {
        List<String> missing = new ArrayList<>();

        if (marketRoutedSms.isPresent()) {
            requireNonBlank(missing, "agent.voice.exotel.api-key", properties.getVoice().getExotel().getApiKey());
            requireNonBlank(missing, "agent.voice.exotel.api-token", properties.getVoice().getExotel().getApiToken());
            requireNonBlank(missing, "agent.voice.exotel.account-sid", properties.getVoice().getExotel().getAccountSid());
            requireNonBlank(missing, "agent.voice.exotel.sms-sender-id", properties.getVoice().getExotel().getSmsSenderId());
            requireNonBlank(missing, "agent.voice.twilio.account-sid", properties.getVoice().getTwilio().getAccountSid());
            requireNonBlank(missing, "agent.voice.twilio.auth-token", properties.getVoice().getTwilio().getAuthToken());
            requireNonBlank(missing, "agent.voice.twilio.from-number", properties.getVoice().getTwilio().getFromNumber());
        }

        if (marketRoutedWhatsApp.isPresent()) {
            requireNonBlank(missing, "agent.gupshup.api-key", gupshupProperties.getApiKey());
            requireNonBlank(missing, "agent.gupshup.source-number", gupshupProperties.getSourceNumber());
            requireNonBlank(missing, "agent.gupshup.app-name", gupshupProperties.getAppName());
            requireNonBlank(missing, "agent.voice.twilio.account-sid", properties.getVoice().getTwilio().getAccountSid());
            requireNonBlank(missing, "agent.voice.twilio.auth-token", properties.getVoice().getTwilio().getAuthToken());
            requireNonBlank(missing, "agent.voice.twilio.whatsapp-from-number", properties.getVoice().getTwilio().getWhatsappFromNumber());
        }

        if (!missing.isEmpty()) {
            throw new IllegalStateException(
                    "A market-routed provider is selected but these required credentials are blank: "
                            + missing.stream().distinct().toList()
                            + ". A blank credential is never caught by Spring's own config binding (these are"
                            + " plain strings defaulting to \"\"), so without this check it would only be"
                            + " discovered the first time a real tenant's message reaches that vendor and gets"
                            + " an auth failure back, in production.");
        }
    }

    private void requireNonBlank(List<String> missing, String property, String value) {
        if (value == null || value.isBlank()) {
            missing.add(property);
        }
    }
}
