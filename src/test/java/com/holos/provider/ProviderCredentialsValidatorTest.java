package com.holos.provider;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.holos.config.AgentProperties;
import com.holos.provider.sms.MarketRoutedSmsProviderPort;
import com.holos.provider.whatsapp.GupshupProperties;
import com.holos.provider.whatsapp.MarketRoutedWhatsAppProviderPort;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ProviderCredentialsValidatorTest {

    @Test
    void neitherMarketRoutedPortPresentValidatesCleanEvenWithNoCredentialsConfigured() {
        ProviderCredentialsValidator validator = new ProviderCredentialsValidator(
                Optional.empty(), Optional.empty(), new AgentProperties(), new GupshupProperties());

        assertThatCode(validator::validate).doesNotThrowAnyException();
    }

    @Test
    void smsMarketRoutedWithAllCredentialsConfiguredValidatesClean() {
        AgentProperties properties = new AgentProperties();
        properties.getVoice().getExotel().setApiKey("k");
        properties.getVoice().getExotel().setApiToken("t");
        properties.getVoice().getExotel().setAccountSid("s");
        properties.getVoice().getExotel().setSmsSenderId("SENDER");
        properties.getVoice().getTwilio().setAccountSid("ACxxx");
        properties.getVoice().getTwilio().setAuthToken("auth");
        properties.getVoice().getTwilio().setFromNumber("+15550001111");

        ProviderCredentialsValidator validator = new ProviderCredentialsValidator(
                Optional.of(mock(MarketRoutedSmsProviderPort.class)), Optional.empty(),
                properties, new GupshupProperties());

        assertThatCode(validator::validate).doesNotThrowAnyException();
    }

    @Test
    void smsMarketRoutedWithBlankCredentialsFailsNamingExactlyWhatsMissing() {
        ProviderCredentialsValidator validator = new ProviderCredentialsValidator(
                Optional.of(mock(MarketRoutedSmsProviderPort.class)), Optional.empty(),
                new AgentProperties(), new GupshupProperties());

        assertThatThrownBy(validator::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("agent.voice.exotel.api-key")
                .hasMessageContaining("agent.voice.exotel.api-token")
                .hasMessageContaining("agent.voice.exotel.account-sid")
                .hasMessageContaining("agent.voice.exotel.sms-sender-id")
                .hasMessageContaining("agent.voice.twilio.account-sid")
                .hasMessageContaining("agent.voice.twilio.auth-token")
                .hasMessageContaining("agent.voice.twilio.from-number");
    }

    @Test
    void whatsAppMarketRoutedWithBlankCredentialsFailsNamingExactlyWhatsMissing() {
        ProviderCredentialsValidator validator = new ProviderCredentialsValidator(
                Optional.empty(), Optional.of(mock(MarketRoutedWhatsAppProviderPort.class)),
                new AgentProperties(), new GupshupProperties());

        assertThatThrownBy(validator::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("agent.gupshup.api-key")
                .hasMessageContaining("agent.gupshup.source-number")
                .hasMessageContaining("agent.gupshup.app-name")
                .hasMessageContaining("agent.voice.twilio.account-sid")
                .hasMessageContaining("agent.voice.twilio.auth-token")
                .hasMessageContaining("agent.voice.twilio.whatsapp-from-number");
    }

    @Test
    void whatsAppMarketRoutedWithAllCredentialsConfiguredValidatesClean() {
        AgentProperties properties = new AgentProperties();
        properties.getVoice().getTwilio().setAccountSid("ACxxx");
        properties.getVoice().getTwilio().setAuthToken("auth");
        properties.getVoice().getTwilio().setWhatsappFromNumber("+15550002222");
        GupshupProperties gupshup = new GupshupProperties();
        gupshup.setApiKey("k");
        gupshup.setSourceNumber("+919000000000");
        gupshup.setAppName("holos");

        ProviderCredentialsValidator validator = new ProviderCredentialsValidator(
                Optional.empty(), Optional.of(mock(MarketRoutedWhatsAppProviderPort.class)),
                properties, gupshup);

        assertThatCode(validator::validate).doesNotThrowAnyException();
    }

    @Test
    void onlyOneCredentialBlankIsNamedWithoutFalselyNamingTheOthers() {
        AgentProperties properties = new AgentProperties();
        properties.getVoice().getExotel().setApiKey("k");
        properties.getVoice().getExotel().setApiToken("t");
        properties.getVoice().getExotel().setAccountSid("s");
        // smsSenderId left blank, deliberately, to isolate this one missing credential.
        properties.getVoice().getTwilio().setAccountSid("ACxxx");
        properties.getVoice().getTwilio().setAuthToken("auth");
        properties.getVoice().getTwilio().setFromNumber("+15550001111");

        ProviderCredentialsValidator validator = new ProviderCredentialsValidator(
                Optional.of(mock(MarketRoutedSmsProviderPort.class)), Optional.empty(),
                properties, new GupshupProperties());

        assertThatThrownBy(validator::validate)
                .hasMessageContaining("agent.voice.exotel.sms-sender-id")
                .hasMessageNotContaining("agent.voice.exotel.api-key")
                .hasMessageNotContaining("agent.voice.twilio.account-sid");
    }
}
