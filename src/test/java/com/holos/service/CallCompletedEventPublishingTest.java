package com.holos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.auth.AuthenticationMethod;
import com.holos.auth.AuthenticationStatus;
import com.holos.auth.CustomerAuthenticationView;
import com.holos.auth.KycStatus;
import com.holos.auth.RiskLevel;
import com.holos.config.AgentProperties;
import com.holos.domain.CallSession;
import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import com.holos.orchestration.LanguageDetector;
import com.holos.orchestration.OrchestrationPipeline;
import com.holos.orchestration.SentimentAnalyzer;
import com.holos.orchestration.inference.DisabledIntentInferencePort;
import com.holos.orchestration.inference.IntentInferenceGateway;
import com.holos.postcall.PostCallAnalysisRunner;
import com.holos.qa.QaRunner;
import com.holos.realtime.RealtimeSessionClient;
import com.holos.sessions.CallSessionPersistence;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Stage 4's three checklist items were all framed as "read-side work over the conversation event
 * stream that already exists" — but nothing published a call-completion event before this. These
 * prove the gap is closed: ending a call now fans out one bounded, transcript-free {@code
 * CallCompleted} event, the signal every Stage 4 consumer will key off.
 */
class CallCompletedEventPublishingTest {

    @Test
    void endingASessionPublishesACallCompletedEvent() {
        List<DomainEvent> published = new ArrayList<>();
        BankingVoiceAgentService service = serviceWithEventPublisher(published::add);

        service.startSession("call-1", "+15551234567");
        service.endSession("call-1");

        assertThat(published).hasSize(1);
        DomainEvent event = published.get(0);
        assertThat(event.type()).isEqualTo("CallCompleted");
        assertThat(event.aggregateId()).isEqualTo("call-1");
        assertThat(event.tenantId()).isEqualTo(CallSession.DEFAULT_TENANT_ID);
        assertThat(event.payload()).containsKeys("durationSeconds", "intent", "escalationRequired", "verification");
        assertThat(event.payload()).doesNotContainKey("transcript");
    }

    @Test
    void endingAnAlreadyEndedSessionDoesNotPublishASecondEvent() {
        List<DomainEvent> published = new ArrayList<>();
        BankingVoiceAgentService service = serviceWithEventPublisher(published::add);
        service.startSession("call-1", "+15551234567");

        service.endSession("call-1");
        service.endSession("call-1");

        assertThat(published).hasSize(1);
    }

    @Test
    void aServiceConstructedWithoutAnEventPublisherStillEndsTheSessionCleanly() {
        // The legacy 7-arg constructor (still used by BankingVoiceAgentServiceTest) leaves
        // eventPublisher null; endSession must not NPE just because nothing is listening.
        BankingVoiceAgentService service = new BankingVoiceAgentService(
                customerAuthService(),
                new IntentClassifier(),
                new PolicyGuardrailService(),
                new TranscriptRedactor(),
                new PromptPolicyService(new AgentProperties()),
                mock(WorkflowToolRouter.class),
                mock(RealtimeSessionClient.class)
        );
        service.startSession("call-1", "+15551234567");

        service.endSession("call-1");
    }

    @Test
    void endingASessionRunsPostCallAnalysisWhenARunnerIsConfigured() {
        PostCallAnalysisRunner runner = mock(PostCallAnalysisRunner.class);
        BankingVoiceAgentService service = serviceWithEventPublisher(event -> { }, runner, null);
        service.startSession("call-1", "+15551234567");

        service.endSession("call-1");

        verify(runner).runForCompletedCall(CallSession.DEFAULT_TENANT_ID, "call-1");
    }

    @Test
    void endingASessionRunsAiQaWhenARunnerIsConfigured() {
        QaRunner runner = mock(QaRunner.class);
        BankingVoiceAgentService service = serviceWithEventPublisher(event -> { }, null, runner);
        service.startSession("call-1", "+15551234567");

        service.endSession("call-1");

        verify(runner).runForCompletedCall(eq(CallSession.DEFAULT_TENANT_ID), eq("call-1"), any(Duration.class));
    }

    private BankingVoiceAgentService serviceWithEventPublisher(EventPublisher eventPublisher) {
        return serviceWithEventPublisher(eventPublisher, null, null);
    }

    private BankingVoiceAgentService serviceWithEventPublisher(
            EventPublisher eventPublisher, PostCallAnalysisRunner postCallAnalysisRunner, QaRunner qaRunner
    ) {
        AgentProperties properties = new AgentProperties();
        return new BankingVoiceAgentService(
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
                null,
                properties,
                null,
                null,
                eventPublisher,
                postCallAnalysisRunner,
                qaRunner,
                null,
                null,
                null,
                null,
                null
        );
    }

    private CustomerAuthService customerAuthService() {
        CustomerAuthService service = mock(CustomerAuthService.class);
        when(service.startCallAuthentication(anyString(), anyString(), anyString(), anyString()))
                .thenReturn(authentication());
        return service;
    }

    private CustomerAuthenticationView authentication() {
        return new CustomerAuthenticationView(
                "auth-call-1",
                "call-1",
                "cust-5551234567",
                KycStatus.VERIFIED,
                RiskLevel.LOW,
                AuthenticationMethod.OTP,
                null,
                AuthenticationStatus.OTP_REQUIRED,
                "******4567",
                0,
                3,
                Instant.now().plusSeconds(600)
        );
    }
}
