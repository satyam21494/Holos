package com.holos.tools;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.auth.AuthenticationMethod;
import com.holos.auth.AuthenticationStatus;
import com.holos.auth.CustomerAuthenticationView;
import com.holos.auth.KycStatus;
import com.holos.auth.RiskLevel;
import com.holos.domain.CallSession;
import com.holos.events.EventPublisher;
import com.holos.handoff.HandoffChannel;
import com.holos.handoff.HandoffRequest;
import com.holos.handoff.HandoffResult;
import com.holos.handoff.HumanHandoffPort;
import com.holos.handoff.HumanHandoffService;
import com.holos.industry.IndustryType;
import com.holos.provider.dtmf.DtmfInjectionPort;
import com.holos.provider.dtmf.DtmfInjectionRequest;
import com.holos.provider.sms.SmsMessage;
import com.holos.provider.sms.SmsProviderPort;
import com.holos.service.ToolCallResult;
import com.holos.tools.custom.CustomToolDefinitionService;
import com.holos.tools.preset.PresetToolExecutor;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PresetToolExecutorTest {

    private SmsProviderPort smsProviderPort;
    private HumanHandoffPort handoffPort;
    private DtmfInjectionPort dtmfInjectionPort;
    private PresetToolExecutor executor;

    @BeforeEach
    void setUp() {
        ToolRegistry registry = new ToolRegistry();
        registry.registerBuiltInTools();
        ToolAuthorizationService authorizationService =
                new ToolAuthorizationService(registry, mock(CustomToolDefinitionService.class));

        smsProviderPort = mock(SmsProviderPort.class);
        handoffPort = mock(HumanHandoffPort.class);
        when(handoffPort.providerName()).thenReturn("test-provider");
        dtmfInjectionPort = mock(DtmfInjectionPort.class);
        HumanHandoffService handoffService = new HumanHandoffService(handoffPort, mock(EventPublisher.class));

        executor = new PresetToolExecutor(authorizationService, smsProviderPort, handoffService, dtmfInjectionPort);
    }

    @Test
    void sendSmsIsAuthorizedForAnyCallerAndCallsTheProvider() {
        // Every call session carries a synthesized customerId from the moment it is created
        // (CallSession's own constructor), so IDENTIFIED — "caller identified but not strongly
        // verified" — is met by any live call, verified or not; this proves the tool actually
        // dispatches to the real provider port once authorized, not that it re-derives that rule.
        ToolCallResult result = executor.sendSms(
                unidentifiedSession(), IndustryType.FINANCIAL_SERVICES, "+15559990000", "Your balance is ready.");

        assertThat(result.executed()).isTrue();
        assertThat(result.success()).isTrue();
        verify(smsProviderPort).send(new SmsMessage("acme-bank", "+15559990000", "Your balance is ready."));
    }

    @Test
    void warmTransferCallsTheHumanHandoffPortAndReturnsItsResult() {
        when(handoffPort.transfer(any(HandoffRequest.class)))
                .thenReturn(HandoffResult.accepted("ref-1", "Transferred."));

        ToolCallResult result = executor.warmTransfer(
                identifiedSession(), IndustryType.FINANCIAL_SERVICES, HandoffChannel.PSTN, "+15550001111");

        assertThat(result.executed()).isTrue();
        assertThat(result.success()).isTrue();
        assertThat(result.referenceId()).isEqualTo("ref-1");
    }

    @Test
    void endCallRequiresConfirmationAndDoesNotFlagTheSessionUntilConfirmed() {
        CallSession session = identifiedSession();

        ToolCallResult first = executor.endCall(session, IndustryType.FINANCIAL_SERVICES);

        assertThat(first.isConfirmationRequired()).isTrue();
        assertThat(session.isEndCallRequested()).isFalse();
    }

    @Test
    void endCallFlagsTheSessionOnceConfirmed() {
        CallSession session = identifiedSession();
        // isPendingActionConfirmed reads the session's own confirmed-pending-action state; simulate a
        // customer who has already confirmed this turn the same way the real turn loop would.
        session.confirmPendingAction();

        ToolCallResult result = executor.endCall(session, IndustryType.FINANCIAL_SERVICES);

        assertThat(result.executed()).isTrue();
        assertThat(session.isEndCallRequested()).isTrue();
    }

    @Test
    void sendDtmfInjectsTheDigitsWithoutRequiringConfirmation() {
        ToolCallResult result = executor.sendDtmf(identifiedSession(), IndustryType.FINANCIAL_SERVICES, "1234#");

        assertThat(result.executed()).isTrue();
        verify(dtmfInjectionPort).inject(new DtmfInjectionRequest("acme-bank", "call-1", "1234#"));
    }

    private CallSession unidentifiedSession() {
        return new CallSession("call-1", "+15551234567", "acme-bank");
    }

    private CallSession identifiedSession() {
        CallSession session = new CallSession("call-1", "+15551234567", "acme-bank");
        session.updateAuthentication(new CustomerAuthenticationView(
                "auth-1",
                "call-1",
                "cust-1",
                KycStatus.VERIFIED,
                RiskLevel.LOW,
                AuthenticationMethod.OTP,
                AuthenticationMethod.OTP,
                AuthenticationStatus.VERIFIED,
                null,
                0,
                3,
                Instant.now().plusSeconds(600)
        ));
        return session;
    }
}
