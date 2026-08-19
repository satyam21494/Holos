package com.holos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.holos.auth.AuthenticationMethod;
import com.holos.auth.AuthenticationStatus;
import com.holos.auth.CustomerAuthenticationView;
import com.holos.auth.KycStatus;
import com.holos.auth.RiskLevel;
import com.holos.config.AgentProperties;
import com.holos.domain.CallSession;
import com.holos.domain.EscalationReason;
import com.holos.handoff.HandoffChannel;
import com.holos.handoff.HandoffRequest;
import com.holos.handoff.HandoffResult;
import com.holos.handoff.HumanHandoffPort;
import com.holos.handoff.HumanHandoffService;
import com.holos.orchestration.LanguageDetector;
import com.holos.orchestration.OrchestrationPipeline;
import com.holos.orchestration.SentimentAnalyzer;
import com.holos.orchestration.inference.DisabledIntentInferencePort;
import com.holos.orchestration.inference.IntentInferenceGateway;
import com.holos.realtime.RealtimeSessionClient;
import com.holos.sessions.CallSessionPersistence;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The handoff contract existed but nothing called it, so escalations only ever spoke a sentence.
 * These assert the escalation path now actually hands the conversation over.
 */
class EscalationHandoffWiringTest {

    private List<HandoffRequest> transfers;
    private BankingVoiceAgentService service;

    @BeforeEach
    void setUp() {
        transfers = new ArrayList<>();
        HumanHandoffPort port = new HumanHandoffPort() {
            @Override
            public HandoffResult transfer(HandoffRequest request) {
                transfers.add(request);
                return HandoffResult.accepted("ref-1", "connected");
            }

            @Override
            public String providerName() {
                return "capturing";
            }
        };

        AgentProperties properties = new AgentProperties();
        properties.getHandoff().setChannel("PSTN");
        properties.getHandoff().setDestination("+18005550000");

        service = new BankingVoiceAgentService(
                customerAuthService(),
                new IntentClassifier(),
                new PolicyGuardrailService(),
                new TranscriptRedactor(),
                new PromptPolicyService(properties),
                mock(WorkflowToolRouter.class),
                mock(RealtimeSessionClient.class),
                CallSessionPersistence.noop(),
                null,
                new OrchestrationPipeline(
                        new SafetyHazardDetector(),
                        new IntentClassifier(),
                        new PolicyGuardrailService(),
                        new LanguageDetector(),
                        new SentimentAnalyzer(),
                        new IntentInferenceGateway(new DisabledIntentInferencePort(), properties)
                ),
                new HumanHandoffService(port, event -> { }),
                properties,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }

    @Test
    void aPolicyEscalationActuallyHandsTheConversationOver() {
        service.startSession("call-1", "+15551234567");

        service.handleCustomerUtterance("call-1", "I want to speak to a human");

        assertThat(transfers).hasSize(1);
        assertThat(transfers.get(0).channel()).isEqualTo(HandoffChannel.PSTN);
        assertThat(transfers.get(0).destination()).isEqualTo("+18005550000");
        assertThat(transfers.get(0).summary().escalationReason())
                .isEqualTo(EscalationReason.CUSTOMER_REQUESTED_AGENT);
    }

    @Test
    void aSafetyHazardHandsOverWithTheHazardReason() {
        service.startSession("call-2", "+15551234567");

        service.handleCustomerUtterance("call-2", "I smell gas in my kitchen");

        assertThat(transfers).hasSize(1);
        assertThat(transfers.get(0).summary().escalationReason())
                .isEqualTo(EscalationReason.SAFETY_HAZARD);
    }

    @Test
    void theHandoffSummaryCarriesTheRedactedTranscriptNotTheRawUtterance() {
        service.startSession("call-3", "+15551234567");

        service.handleCustomerUtterance("call-3", "my card 4111111111111111 has fraud on it");

        assertThat(transfers).hasSize(1);
        assertThat(transfers.get(0).summary().recentTranscript())
                .noneMatch(line -> line.contains("4111111111111111"));
    }

    @Test
    void aFailingHandoffProviderDoesNotBreakTheCustomerFacingTurn() {
        HumanHandoffPort throwing = new HumanHandoffPort() {
            @Override
            public HandoffResult transfer(HandoffRequest request) {
                throw new IllegalStateException("provider exploded");
            }

            @Override
            public String providerName() {
                return "throwing";
            }
        };
        AgentProperties properties = new AgentProperties();
        BankingVoiceAgentService fragile = new BankingVoiceAgentService(
                customerAuthService(),
                new IntentClassifier(),
                new PolicyGuardrailService(),
                new TranscriptRedactor(),
                new PromptPolicyService(properties),
                mock(WorkflowToolRouter.class),
                mock(RealtimeSessionClient.class),
                CallSessionPersistence.noop(),
                null,
                new OrchestrationPipeline(
                        new SafetyHazardDetector(),
                        new IntentClassifier(),
                        new PolicyGuardrailService(),
                        new LanguageDetector(),
                        new SentimentAnalyzer(),
                        new IntentInferenceGateway(new DisabledIntentInferencePort(), properties)
                ),
                new HumanHandoffService(throwing, event -> { }),
                properties,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
        fragile.startSession("call-4", "+15551234567");

        // The customer still gets a coherent turn even though the transfer could not be placed.
        assertThat(fragile.handleCustomerUtterance("call-4", "I want to speak to a human").text())
                .isNotBlank();
    }

    private CustomerAuthService customerAuthService() {
        CustomerAuthService authService = mock(CustomerAuthService.class);
        when(authService.startCallAuthentication(anyString(), anyString(), anyString(), anyString()))
                .thenReturn(authentication());
        when(authService.isVerified(anyString(), anyString(), anyString())).thenReturn(true);
        when(authService.requiresHuman(any(CustomerAuthenticationView.class))).thenReturn(false);
        return authService;
    }

    private CustomerAuthenticationView authentication() {
        return new CustomerAuthenticationView(
                "auth-1",
                "call-1",
                "cust-1",
                KycStatus.VERIFIED,
                RiskLevel.LOW,
                AuthenticationMethod.OTP,
                null,
                AuthenticationStatus.OTP_REQUIRED,
                null,
                0,
                3,
                Instant.now().plusSeconds(600)
        );
    }
}
