package com.holos.monitoring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.holos.domain.CallSession;
import com.holos.domain.SentimentSignal;
import com.holos.service.BankingVoiceAgentService;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class LiveCallMonitoringServiceTest {

    @Test
    void returnsALiveViewOfAnOwnedCall() {
        BankingVoiceAgentService bankingVoiceAgentService = mock(BankingVoiceAgentService.class);
        CallSession session = new CallSession("call-1", "+15551234567", "acme-bank");
        session.appendRedactedTranscript("customer", "I want a refund");
        session.updateSentiment(SentimentSignal.FRUSTRATED);
        when(bankingVoiceAgentService.findSession("call-1")).thenReturn(Optional.of(session));
        LiveCallMonitoringService service = new LiveCallMonitoringService(bankingVoiceAgentService);

        LiveCallView view = service.requireLiveCall("acme-bank", "call-1");

        assertThat(view.sessionId()).isEqualTo("call-1");
        assertThat(view.tenantId()).isEqualTo("acme-bank");
        assertThat(view.sentiment()).isEqualTo(SentimentSignal.FRUSTRATED);
        assertThat(view.transcript()).contains("customer: I want a refund");
    }

    @Test
    void aCallBelongingToAnotherTenantIsUnknown() {
        BankingVoiceAgentService bankingVoiceAgentService = mock(BankingVoiceAgentService.class);
        CallSession session = new CallSession("call-1", "+15551234567", "acme-bank");
        when(bankingVoiceAgentService.findSession("call-1")).thenReturn(Optional.of(session));
        LiveCallMonitoringService service = new LiveCallMonitoringService(bankingVoiceAgentService);

        assertThatThrownBy(() -> service.requireLiveCall("other-bank", "call-1"))
                .isInstanceOf(jakarta.persistence.EntityNotFoundException.class)
                .hasMessageContaining("Unknown call");
    }

    @Test
    void aSessionIdThatIsNotARealCallIsUnknown() {
        BankingVoiceAgentService bankingVoiceAgentService = mock(BankingVoiceAgentService.class);
        when(bankingVoiceAgentService.findSession("call-1")).thenReturn(Optional.empty());
        LiveCallMonitoringService service = new LiveCallMonitoringService(bankingVoiceAgentService);

        assertThatThrownBy(() -> service.requireLiveCall("acme-bank", "call-1"))
                .isInstanceOf(jakarta.persistence.EntityNotFoundException.class)
                .hasMessageContaining("Unknown call");
    }
}
