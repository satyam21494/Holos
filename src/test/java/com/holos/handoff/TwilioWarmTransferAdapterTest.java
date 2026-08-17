package com.holos.handoff;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.auth.AuthenticationMethod;
import com.holos.config.AgentProperties;
import com.holos.domain.CallIntent;
import com.holos.voice.TwilioCallUpdateCommand;
import com.holos.voice.TwilioOutboundCallClient;
import com.holos.voice.TwilioOutboundCallCommand;
import com.holos.voice.TwilioOutboundCallResult;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class TwilioWarmTransferAdapterTest {

    @Test
    void bridgesTheCallerIntoAConferenceThenDialsTheAgentIntoTheSameOne() {
        TwilioOutboundCallClient client = mock(TwilioOutboundCallClient.class);
        when(client.createCall(any())).thenReturn(new TwilioOutboundCallResult("CAagent", "queued"));
        TwilioWarmTransferAdapter adapter = new TwilioWarmTransferAdapter(client, properties());

        HandoffResult result = adapter.transfer(new HandoffRequest(
                HandoffChannel.PSTN, "+15559998888", summary("CAcustomer")));

        assertThat(result.accepted()).isTrue();
        assertThat(result.providerReference()).isEqualTo("CAagent");

        ArgumentCaptor<TwilioCallUpdateCommand> updateCaptor = ArgumentCaptor.forClass(TwilioCallUpdateCommand.class);
        verify(client).updateCall(updateCaptor.capture());
        assertThat(updateCaptor.getValue().callSid()).isEqualTo("CAcustomer");
        assertThat(updateCaptor.getValue().twimlUrl()).isEqualTo(
                "https://demo.example.com/voice/twilio/conference/conf-CAcustomer");

        ArgumentCaptor<TwilioOutboundCallCommand> createCaptor = ArgumentCaptor.forClass(TwilioOutboundCallCommand.class);
        verify(client).createCall(createCaptor.capture());
        assertThat(createCaptor.getValue().toNumber()).isEqualTo("+15559998888");
        assertThat(createCaptor.getValue().webhookUrl()).isEqualTo(
                "https://demo.example.com/voice/twilio/conference/conf-CAcustomer");
    }

    @Test
    void rejectsANonPstnChannelRatherThanMisdialingTheDestination() {
        TwilioOutboundCallClient client = mock(TwilioOutboundCallClient.class);
        TwilioWarmTransferAdapter adapter = new TwilioWarmTransferAdapter(client, properties());

        HandoffResult result = adapter.transfer(new HandoffRequest(
                HandoffChannel.SIP, "sip:agent@example.com", summary("CAcustomer")));

        assertThat(result.accepted()).isFalse();
        verify(client, never()).updateCall(any());
        verify(client, never()).createCall(any());
    }

    @Test
    void rejectsWhenNoDestinationIsGiven() {
        TwilioOutboundCallClient client = mock(TwilioOutboundCallClient.class);
        TwilioWarmTransferAdapter adapter = new TwilioWarmTransferAdapter(client, properties());

        HandoffResult result = adapter.transfer(new HandoffRequest(
                HandoffChannel.PSTN, "  ", summary("CAcustomer")));

        assertThat(result.accepted()).isFalse();
        verify(client, never()).updateCall(any());
    }

    @Test
    void doesNotDialTheAgentWhenBridgingTheCallerFails() {
        TwilioOutboundCallClient client = mock(TwilioOutboundCallClient.class);
        doThrow(new IllegalStateException("call already ended")).when(client).updateCall(any());
        TwilioWarmTransferAdapter adapter = new TwilioWarmTransferAdapter(client, properties());

        HandoffResult result = adapter.transfer(new HandoffRequest(
                HandoffChannel.PSTN, "+15559998888", summary("CAcustomer")));

        assertThat(result.accepted()).isFalse();
        verify(client, never()).createCall(any());
    }

    @Test
    void reportsRejectionWhenTheCallerIsBridgedButDialingTheAgentFails() {
        TwilioOutboundCallClient client = mock(TwilioOutboundCallClient.class);
        when(client.createCall(any())).thenThrow(new IllegalStateException("carrier declined"));
        TwilioWarmTransferAdapter adapter = new TwilioWarmTransferAdapter(client, properties());

        HandoffResult result = adapter.transfer(new HandoffRequest(
                HandoffChannel.PSTN, "+15559998888", summary("CAcustomer")));

        // The caller was already redirected into the conference at this point (updateCall
        // succeeded above) -- a named, real limitation of this slice, not a silent bug: there is
        // no automatic fallback to move them back out. Asserting the honest current behavior.
        assertThat(result.accepted()).isFalse();
        verify(client).updateCall(any());
    }

    private AgentProperties properties() {
        AgentProperties properties = new AgentProperties();
        properties.setPublicBaseUrl("https://demo.example.com");
        AgentProperties.Twilio twilio = properties.getVoice().getTwilio();
        twilio.setAccountSid("AC123");
        twilio.setAuthToken("secret-token");
        twilio.setFromNumber("+15550001111");
        return properties;
    }

    private HandoffSummary summary(String sessionId) {
        return new HandoffSummary(
                sessionId, "acme-bank", "***-5678", "cust-1", null,
                AuthenticationMethod.OTP, 0, CallIntent.BALANCE_INQUIRY, null,
                List.of(), List.of(), "", Instant.now());
    }
}
