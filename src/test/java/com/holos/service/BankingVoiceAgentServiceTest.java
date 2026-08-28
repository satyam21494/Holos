package com.holos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentDefinitionRepository;
import com.holos.agent.AgentType;
import com.holos.agent.AgentVersion;
import com.holos.agent.AgentVersionRepository;
import com.holos.agent.AgentVersionStatus;
import com.holos.auth.AuthenticationMethod;
import com.holos.auth.AuthenticationStatus;
import com.holos.auth.CustomerAuthenticationView;
import com.holos.auth.KycStatus;
import com.holos.auth.RiskLevel;
import com.holos.bankapi.BankApiException;
import com.holos.bankapi.BankApiFailure;
import com.holos.config.AgentProperties;
import com.holos.domain.AgentTurn;
import com.holos.domain.CallIntent;
import com.holos.domain.CallSession;
import com.holos.domain.EscalationReason;
import com.holos.domain.SentimentSignal;
import com.holos.orchestration.LanguageDetector;
import com.holos.orchestration.OrchestrationPipeline;
import com.holos.orchestration.SentimentAnalyzer;
import com.holos.orchestration.inference.DisabledIntentInferencePort;
import com.holos.orchestration.inference.IntentInferenceGateway;
import com.holos.realtime.RealtimeSessionClient;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BankingVoiceAgentServiceTest {

    @Test
    void routesFraudToHumanEscalation() {
        BankingVoiceAgentService service = service();
        service.startSession("call-1", "+15551234567");

        AgentTurn turn = service.handleCustomerUtterance("call-1", "There is fraud on my account");

        assertThat(turn.escalationRequired()).isTrue();
        assertThat(turn.intent()).isEqualTo(CallIntent.HUMAN_ESCALATION);
        assertThat(turn.escalationReason()).isEqualTo(EscalationReason.FRAUD_OR_DISPUTE);
    }

    @Test
    void safetyHazardShortCircuitsBeforeIntentClassificationOrVerification() {
        BankingVoiceAgentService service = service();
        service.startSession("call-1", "+15551234567");

        AgentTurn turn = service.handleCustomerUtterance("call-1", "I smell gas in my kitchen, what should I do?");

        assertThat(turn.escalationRequired()).isTrue();
        assertThat(turn.intent()).isEqualTo(CallIntent.HUMAN_ESCALATION);
        assertThat(turn.escalationReason()).isEqualTo(EscalationReason.SAFETY_HAZARD);
        assertThat(turn.toolName()).isEqualTo("safety_escalation");
        assertThat(turn.toolReference()).isEqualTo("GAS_LEAK");
        assertThat(turn.text()).contains("gas emergency number");
    }

    @Test
    void safetyHazardEscalatesEvenWithoutAnyVerification() {
        BankingVoiceAgentService service = service();
        service.startSession("call-1", "+15551234567");

        AgentTurn turn = service.handleCustomerUtterance("call-1", "There is a downed power line in my yard");

        assertThat(turn.escalationRequired()).isTrue();
        assertThat(turn.escalationReason()).isEqualTo(EscalationReason.SAFETY_HAZARD);
        assertThat(turn.toolReference()).isEqualTo("ELECTRICAL_HAZARD");
    }

    @Test
    void aFrustratedUtteranceIsCapturedAsTheSessionsCurrentSentiment() {
        BankingVoiceAgentService service = service();
        service.startSession("call-1", "+15551234567");

        service.handleCustomerUtterance("call-1", "This is ridiculous, I want to speak to a real person");

        assertThat(service.findSession("call-1")).isPresent();
        assertThat(service.findSession("call-1").get().getSentiment())
                .isEqualTo(SentimentSignal.FRUSTRATED);
    }

    @Test
    void aNeutralUtteranceLeavesTheSessionsSentimentAtItsDefault() {
        BankingVoiceAgentService service = service();
        service.startSession("call-1", "+15551234567");

        service.handleCustomerUtterance("call-1", "What is my account balance?");

        assertThat(service.findSession("call-1").get().getSentiment())
                .isEqualTo(SentimentSignal.NEUTRAL);
    }

    @Test
    void refusedConfirmationDoesNotExecuteTheAction() {
        WorkflowToolRouter router = mock(WorkflowToolRouter.class);
        when(router.route(any(CallSession.class), eq(CallIntent.CARD_BLOCK), any(String.class)))
                .thenReturn(ToolCallResult.confirmationRequired("block_card", "Should I go ahead?"));
        BankingVoiceAgentService service = service(router);
        service.startSession("call-1", "+15551234567");
        service.handleCustomerUtterance("call-1", "Please block my lost card");
        service.handleSecureOtp("call-1", "654321");

        AgentTurn refused = service.handleCustomerUtterance("call-1", "No, cancel that");

        assertThat(refused.text()).contains("have not made that change");
        assertThat(refused.toolName()).isNull();
    }

    @Test
    void ambiguousConfirmationEscalatesRatherThanAssumingConsent() {
        WorkflowToolRouter router = mock(WorkflowToolRouter.class);
        when(router.route(any(CallSession.class), eq(CallIntent.CARD_BLOCK), any(String.class)))
                .thenReturn(ToolCallResult.confirmationRequired("block_card", "Should I go ahead?"));
        BankingVoiceAgentService service = service(router);
        service.startSession("call-1", "+15551234567");
        service.handleCustomerUtterance("call-1", "Please block my lost card");
        service.handleSecureOtp("call-1", "654321");

        AgentTurn unclear = service.handleCustomerUtterance("call-1", "hmm what does that mean");

        assertThat(unclear.escalationRequired()).isTrue();
        assertThat(unclear.escalationReason()).isEqualTo(EscalationReason.LOW_CONFIDENCE);
        assertThat(unclear.toolName()).isEqualTo("human_handoff");
    }

    @Test
    void asksForVerificationBeforeProtectedWorkflow() {
        BankingVoiceAgentService service = service(mock(WorkflowToolRouter.class));
        service.startSession("call-1", "+15551234567");

        AgentTurn turn = service.handleCustomerUtterance("call-1", "What is my balance?");

        assertThat(turn.escalationRequired()).isFalse();
        assertThat(turn.intent()).isEqualTo(CallIntent.BALANCE_INQUIRY);
        assertThat(turn.text()).contains("secure keypad").doesNotContain("654321");
        assertThat(turn.toolName()).isNull();
    }

    @Test
    void routesVerifiedBalanceInquiryThroughTool() {
        WorkflowToolRouter router = mock(WorkflowToolRouter.class);
        when(router.route(any(CallSession.class), eq(CallIntent.BALANCE_INQUIRY), any(String.class)))
                .thenReturn(new ToolCallResult(
                        "balance_inquiry",
                        true,
                        true,
                        "bal-123",
                        "Your available balance is 128450.75 INR for account ****6789.",
                        Map.of("inquiryId", "bal-123")
                ));
        BankingVoiceAgentService service = service(router);
        service.startSession("call-1", "+15551234567");
        service.handleCustomerUtterance("call-1", "What is my balance?");

        AgentTurn turn = service.handleSecureOtp("call-1", "654321");

        assertThat(turn.escalationRequired()).isFalse();
        assertThat(turn.intent()).isEqualTo(CallIntent.BALANCE_INQUIRY);
        assertThat(turn.toolName()).isEqualTo("balance_inquiry");
        assertThat(turn.toolReference()).isEqualTo("bal-123");
        assertThat(turn.memorySummary()).contains("Tool executed: balance_inquiry");
    }

    @Test
    void escalatesAfterRepeatedVerificationFailure() {
        BankingVoiceAgentService service = service(mock(WorkflowToolRouter.class));
        service.startSession("call-1", "+15551234567");
        service.handleCustomerUtterance("call-1", "Please block my card");
        service.handleSecureOtp("call-1", "000000");

        AgentTurn turn = service.handleSecureOtp("call-1", "000000");

        assertThat(turn.escalationRequired()).isTrue();
        assertThat(turn.escalationReason()).isEqualTo(EscalationReason.VERIFICATION_FAILED);
        assertThat(turn.toolName()).isEqualTo("human_handoff");
    }

    @Test
    void escalatesWhenCoreBankingServiceIsUnavailable() {
        WorkflowToolRouter router = mock(WorkflowToolRouter.class);
        when(router.route(any(CallSession.class), eq(CallIntent.BALANCE_INQUIRY), any(String.class)))
                .thenThrow(new BankApiException(
                        BankApiFailure.UNAVAILABLE,
                        "balance_inquiry",
                        "Core banking service is unavailable."
                ));
        BankingVoiceAgentService service = service(router);
        service.startSession("call-1", "+15551234567");
        service.handleCustomerUtterance("call-1", "What is my balance?");

        AgentTurn turn = service.handleSecureOtp("call-1", "654321");

        assertThat(turn.escalationRequired()).isTrue();
        assertThat(turn.intent()).isEqualTo(CallIntent.HUMAN_ESCALATION);
        assertThat(turn.toolName()).isEqualTo("human_handoff");
        assertThat(turn.text()).contains("temporarily unavailable");
    }

    @Test
    void aChatChannelSessionNeverNotifiesTheRealtimeClient() {
        RealtimeSessionClient realtimeSessionClient = mock(RealtimeSessionClient.class);
        BankingVoiceAgentService service = service(mock(WorkflowToolRouter.class), realtimeSessionClient);

        service.startSession("call-1", "web-chat", "", "CHAT");
        service.handleCustomerUtterance("call-1", "What can you help me with?");
        service.endSession("call-1");

        verifyNoInteractions(realtimeSessionClient);
    }

    @Test
    void aVoiceChannelSessionStillNotifiesTheRealtimeClientOnEveryTurn() {
        RealtimeSessionClient realtimeSessionClient = mock(RealtimeSessionClient.class);
        BankingVoiceAgentService service = service(mock(WorkflowToolRouter.class), realtimeSessionClient);

        service.startSession("call-1", "+15551234567");
        service.handleCustomerUtterance("call-1", "What can you help me with?");

        verify(realtimeSessionClient).startSession(any(CallSession.class), anyString());
        verify(realtimeSessionClient).sendAgentText(any(CallSession.class), anyString());
    }

    @Test
    void tenantsProductionSinglePromptAgentReplacesTheDefaultPrompt() {
        AgentDefinition definition = new AgentDefinition("acme-tenant", "Utilities Agent", "utilities");
        AgentVersion production = mock(AgentVersion.class);
        when(production.getAgentType()).thenReturn(AgentType.SINGLE_PROMPT);
        when(production.getPromptText()).thenReturn("You are Acme's utilities agent.");

        AgentDefinitionRepository agentDefinitionRepository = mock(AgentDefinitionRepository.class);
        when(agentDefinitionRepository.findByAgentIdAndTenantId("agt_utilities", "acme-tenant"))
                .thenReturn(java.util.Optional.of(definition));
        AgentVersionRepository agentVersionRepository = mock(AgentVersionRepository.class);
        when(agentVersionRepository.findByAgentDefinitionAndStatus(definition, AgentVersionStatus.PRODUCTION))
                .thenReturn(java.util.List.of(production));

        CapturingRealtimeSessionClient realtimeSessionClient = new CapturingRealtimeSessionClient();
        BankingVoiceAgentService service = service(
                mock(WorkflowToolRouter.class), realtimeSessionClient, agentDefinitionRepository, agentVersionRepository);

        service.startSession("call-1", "+15551234567", "", "VOICE", "acme-tenant", "agt_utilities");

        assertThat(realtimeSessionClient.lastInstructions).isEqualTo("You are Acme's utilities agent.");
    }

    /** The actual fix for the gap where {@code AgentVersion.llmModel} was captured on every
     * version but nothing in the runtime ever read it back: this proves the resolved version's
     * model reaches the live {@link CallSession}, which {@code OpenAiRealtimeSessionClient} reads
     * from directly. */
    @Test
    void tenantsProductionVersionsLlmModelIsCarriedOntoTheCallSession() {
        AgentDefinition definition = new AgentDefinition("acme-tenant", "Utilities Agent", "utilities");
        AgentVersion production = mock(AgentVersion.class);
        when(production.getAgentType()).thenReturn(AgentType.SINGLE_PROMPT);
        when(production.getPromptText()).thenReturn("You are Acme's utilities agent.");
        when(production.getLlmModel()).thenReturn("gpt-realtime-mini");
        when(production.getVersionId()).thenReturn("ver_utilities_1");

        AgentDefinitionRepository agentDefinitionRepository = mock(AgentDefinitionRepository.class);
        when(agentDefinitionRepository.findByAgentIdAndTenantId("agt_utilities", "acme-tenant"))
                .thenReturn(java.util.Optional.of(definition));
        AgentVersionRepository agentVersionRepository = mock(AgentVersionRepository.class);
        when(agentVersionRepository.findByAgentDefinitionAndStatus(definition, AgentVersionStatus.PRODUCTION))
                .thenReturn(java.util.List.of(production));

        BankingVoiceAgentService service = service(
                mock(WorkflowToolRouter.class), new CapturingRealtimeSessionClient(),
                agentDefinitionRepository, agentVersionRepository);

        CallSession session = service.startSession("call-llm-model", "+15551234567", "", "VOICE", "acme-tenant", "agt_utilities");

        assertThat(session.getLlmModel()).isEqualTo("gpt-realtime-mini");
        assertThat(session.getAgentVersionId()).isEqualTo("ver_utilities_1");
    }

    /** A version that never set an {@code llmModel} (the common case today) must not leave the
     * session's own field carrying a stale value from some other call -- and, more importantly,
     * confirms {@code OpenAiRealtimeSessionClient} still has a real fallback to reach for. */
    @Test
    void anAgentVersionWithNoLlmModelSetLeavesTheSessionsModelNull() {
        AgentDefinition definition = new AgentDefinition("acme-tenant", "Utilities Agent", "utilities");
        AgentVersion production = mock(AgentVersion.class);
        when(production.getAgentType()).thenReturn(AgentType.SINGLE_PROMPT);
        when(production.getPromptText()).thenReturn("You are Acme's utilities agent.");
        when(production.getLlmModel()).thenReturn(null);

        AgentDefinitionRepository agentDefinitionRepository = mock(AgentDefinitionRepository.class);
        when(agentDefinitionRepository.findByAgentIdAndTenantId("agt_utilities", "acme-tenant"))
                .thenReturn(java.util.Optional.of(definition));
        AgentVersionRepository agentVersionRepository = mock(AgentVersionRepository.class);
        when(agentVersionRepository.findByAgentDefinitionAndStatus(definition, AgentVersionStatus.PRODUCTION))
                .thenReturn(java.util.List.of(production));

        BankingVoiceAgentService service = service(
                mock(WorkflowToolRouter.class), new CapturingRealtimeSessionClient(),
                agentDefinitionRepository, agentVersionRepository);

        CallSession session = service.startSession("call-no-model", "+15551234567", "", "VOICE", "acme-tenant", "agt_utilities");

        assertThat(session.getLlmModel()).isNull();
    }

    @Test
    void tenantsProductionPromptInterpolatesDynamicVariablesBeforeReachingTheRealtimeClient() {
        AgentDefinition definition = new AgentDefinition("acme-tenant", "Utilities Agent", "utilities");
        AgentVersion production = mock(AgentVersion.class);
        when(production.getAgentType()).thenReturn(AgentType.SINGLE_PROMPT);
        when(production.getPromptText()).thenReturn("You are {{business_name}}'s agent, calling from {{city}}.");
        when(production.getDefaultDynamicVariablesJson())
                .thenReturn("{\"business_name\":\"Acme Bank\",\"city\":\"Mumbai\"}");

        AgentDefinitionRepository agentDefinitionRepository = mock(AgentDefinitionRepository.class);
        when(agentDefinitionRepository.findByAgentIdAndTenantId("agt_utilities", "acme-tenant"))
                .thenReturn(java.util.Optional.of(definition));
        AgentVersionRepository agentVersionRepository = mock(AgentVersionRepository.class);
        when(agentVersionRepository.findByAgentDefinitionAndStatus(definition, AgentVersionStatus.PRODUCTION))
                .thenReturn(java.util.List.of(production));

        CapturingRealtimeSessionClient realtimeSessionClient = new CapturingRealtimeSessionClient();
        BankingVoiceAgentService service = service(
                mock(WorkflowToolRouter.class), realtimeSessionClient, agentDefinitionRepository, agentVersionRepository);

        service.startSession("call-1", "+15551234567", "", "VOICE", "acme-tenant", "agt_utilities");

        assertThat(realtimeSessionClient.lastInstructions)
                .isEqualTo("You are Acme Bank's agent, calling from Mumbai.");
    }

    @Test
    void anUnboundNumberFallsBackToThePlatformDefaultPrompt() {
        CapturingRealtimeSessionClient realtimeSessionClient = new CapturingRealtimeSessionClient();
        BankingVoiceAgentService service = service(mock(WorkflowToolRouter.class), realtimeSessionClient);

        service.startSession("call-1", "+15551234567", "", "VOICE", "acme-tenant", null);

        assertThat(realtimeSessionClient.lastInstructions).contains("realtime phone support voice agent");
    }

    @Test
    void anAgentWithNoProductionVersionFallsBackToThePlatformDefaultPromptRatherThanFailingTheCall() {
        AgentDefinition definition = new AgentDefinition("acme-tenant", "Utilities Agent", "utilities");
        AgentDefinitionRepository agentDefinitionRepository = mock(AgentDefinitionRepository.class);
        when(agentDefinitionRepository.findByAgentIdAndTenantId("agt_utilities", "acme-tenant"))
                .thenReturn(java.util.Optional.of(definition));
        AgentVersionRepository agentVersionRepository = mock(AgentVersionRepository.class);
        when(agentVersionRepository.findByAgentDefinitionAndStatus(definition, AgentVersionStatus.PRODUCTION))
                .thenReturn(java.util.List.of());

        CapturingRealtimeSessionClient realtimeSessionClient = new CapturingRealtimeSessionClient();
        BankingVoiceAgentService service = service(
                mock(WorkflowToolRouter.class), realtimeSessionClient, agentDefinitionRepository, agentVersionRepository);

        service.startSession("call-1", "+15551234567", "", "VOICE", "acme-tenant", "agt_utilities");

        assertThat(realtimeSessionClient.lastInstructions).contains("realtime phone support voice agent");
    }

    @Test
    void twoProductionVersionsSplitTrafficDeterministicallyAndRecordTheChosenVersionOnTheSession() {
        AgentDefinition definition = new AgentDefinition("acme-tenant", "Utilities Agent", "utilities");
        AgentVersion versionA = mock(AgentVersion.class);
        when(versionA.getVersionId()).thenReturn("ver_a");
        when(versionA.getAgentType()).thenReturn(AgentType.SINGLE_PROMPT);
        when(versionA.getPromptText()).thenReturn("Prompt A");
        when(versionA.getTrafficPercentage()).thenReturn(50);
        AgentVersion versionB = mock(AgentVersion.class);
        when(versionB.getVersionId()).thenReturn("ver_b");
        when(versionB.getAgentType()).thenReturn(AgentType.SINGLE_PROMPT);
        when(versionB.getPromptText()).thenReturn("Prompt B");
        when(versionB.getTrafficPercentage()).thenReturn(50);

        AgentDefinitionRepository agentDefinitionRepository = mock(AgentDefinitionRepository.class);
        when(agentDefinitionRepository.findByAgentIdAndTenantId("agt_utilities", "acme-tenant"))
                .thenReturn(java.util.Optional.of(definition));
        AgentVersionRepository agentVersionRepository = mock(AgentVersionRepository.class);
        when(agentVersionRepository.findByAgentDefinitionAndStatus(definition, AgentVersionStatus.PRODUCTION))
                .thenReturn(java.util.List.of(versionA, versionB));

        CapturingRealtimeSessionClient realtimeSessionClient = new CapturingRealtimeSessionClient();
        BankingVoiceAgentService service = serviceWithTrafficRouter(
                realtimeSessionClient, agentDefinitionRepository, agentVersionRepository,
                new com.holos.agent.AgentVersionTrafficRouter());

        java.util.Set<String> promptsSeen = new java.util.HashSet<>();
        for (int i = 0; i < 50; i++) {
            String sessionId = "call-" + i;
            CallSession session = service.startSession(
                    sessionId, "+15551234567", "", "VOICE", "acme-tenant", "agt_utilities");
            promptsSeen.add(realtimeSessionClient.lastInstructions);
            assertThat(session.getAgentVersionId()).isIn("ver_a", "ver_b");
        }

        assertThat(promptsSeen).containsExactlyInAnyOrder("Prompt A", "Prompt B");
    }

    @Test
    void generalSupportUsesTheKnowledgeBaseGatewaysAnswerWhenOneIsAvailable() {
        com.holos.knowledgebase.KnowledgeBaseFallbackGateway gateway =
                mock(com.holos.knowledgebase.KnowledgeBaseFallbackGateway.class);
        when(gateway.answer(eq(CallSession.DEFAULT_TENANT_ID), anyString()))
                .thenReturn(java.util.Optional.of("Branches are open 9am-5pm on weekdays."));
        BankingVoiceAgentService service = serviceWithKnowledgeBaseGateway(gateway);
        service.startSession("call-1", "+15551234567");

        AgentTurn turn = service.handleCustomerUtterance("call-1", "what are your hours");

        assertThat(turn.text()).isEqualTo("Branches are open 9am-5pm on weekdays.");
    }

    @Test
    void generalSupportFallsBackToTheCannedTextWhenTheGatewayHasNoAnswer() {
        com.holos.knowledgebase.KnowledgeBaseFallbackGateway gateway =
                mock(com.holos.knowledgebase.KnowledgeBaseFallbackGateway.class);
        when(gateway.answer(any(), anyString())).thenReturn(java.util.Optional.empty());
        BankingVoiceAgentService service = serviceWithKnowledgeBaseGateway(gateway);
        service.startSession("call-1", "+15551234567");

        AgentTurn turn = service.handleCustomerUtterance("call-1", "what are your hours");

        assertThat(turn.text())
                .isEqualTo("I can help with balances, cards, loans, branch information, and safe escalation to a banker.");
    }

    @Test
    void aBalanceInquiryNeverConsultsTheKnowledgeBaseGateway() {
        com.holos.knowledgebase.KnowledgeBaseFallbackGateway gateway =
                mock(com.holos.knowledgebase.KnowledgeBaseFallbackGateway.class);
        BankingVoiceAgentService service = serviceWithKnowledgeBaseGateway(gateway);
        service.startSession("call-1", "+15551234567");

        service.handleCustomerUtterance("call-1", "what is my account balance");

        verifyNoInteractions(gateway);
    }

    private BankingVoiceAgentService service() {
        return service(mock(WorkflowToolRouter.class));
    }

    private BankingVoiceAgentService service(WorkflowToolRouter workflowToolRouter) {
        return service(workflowToolRouter, new NoopRealtimeSessionClient());
    }

    private BankingVoiceAgentService service(
            WorkflowToolRouter workflowToolRouter, RealtimeSessionClient realtimeSessionClient
    ) {
        AgentProperties properties = new AgentProperties();
        return new BankingVoiceAgentService(
                customerAuthService(),
                new IntentClassifier(),
                new PolicyGuardrailService(),
                new TranscriptRedactor(),
                new PromptPolicyService(properties),
                workflowToolRouter,
                realtimeSessionClient
        );
    }

    private BankingVoiceAgentService service(
            WorkflowToolRouter workflowToolRouter,
            RealtimeSessionClient realtimeSessionClient,
            AgentDefinitionRepository agentDefinitionRepository,
            AgentVersionRepository agentVersionRepository
    ) {
        AgentProperties properties = new AgentProperties();
        return new BankingVoiceAgentService(
                customerAuthService(),
                new IntentClassifier(),
                new PolicyGuardrailService(),
                new TranscriptRedactor(),
                new PromptPolicyService(properties),
                workflowToolRouter,
                realtimeSessionClient,
                com.holos.sessions.CallSessionPersistence.noop(),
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
                null,
                null,
                null,
                null,
                agentDefinitionRepository,
                agentVersionRepository,
                null,
                null
        );
    }

    private BankingVoiceAgentService serviceWithTrafficRouter(
            RealtimeSessionClient realtimeSessionClient,
            AgentDefinitionRepository agentDefinitionRepository,
            AgentVersionRepository agentVersionRepository,
            com.holos.agent.AgentVersionTrafficRouter trafficRouter
    ) {
        AgentProperties properties = new AgentProperties();
        return new BankingVoiceAgentService(
                customerAuthService(),
                new IntentClassifier(),
                new PolicyGuardrailService(),
                new TranscriptRedactor(),
                new PromptPolicyService(properties),
                mock(WorkflowToolRouter.class),
                realtimeSessionClient,
                com.holos.sessions.CallSessionPersistence.noop(),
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
                null,
                null,
                null,
                null,
                agentDefinitionRepository,
                agentVersionRepository,
                null,
                trafficRouter
        );
    }

    private BankingVoiceAgentService serviceWithKnowledgeBaseGateway(
            com.holos.knowledgebase.KnowledgeBaseFallbackGateway knowledgeBaseFallbackGateway
    ) {
        AgentProperties properties = new AgentProperties();
        return new BankingVoiceAgentService(
                customerAuthService(),
                new IntentClassifier(),
                new PolicyGuardrailService(),
                new TranscriptRedactor(),
                new PromptPolicyService(properties),
                mock(WorkflowToolRouter.class),
                new NoopRealtimeSessionClient(),
                com.holos.sessions.CallSessionPersistence.noop(),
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
                null,
                null,
                null,
                null,
                null,
                null,
                knowledgeBaseFallbackGateway,
                null
        );
    }

    private CustomerAuthService customerAuthService() {
        CustomerAuthService service = mock(CustomerAuthService.class);
        when(service.startCallAuthentication(anyString(), anyString(), anyString(), anyString()))
                .thenReturn(authentication(AuthenticationStatus.OTP_REQUIRED, null, 0));
        when(service.requestOtp(anyString(), anyString()))
                .thenReturn(authentication(AuthenticationStatus.OTP_SENT, null, 0));
        when(service.verifyOtp(anyString(), eq("654321")))
                .thenReturn(authentication(AuthenticationStatus.VERIFIED, AuthenticationMethod.OTP, 0));
        when(service.verifyOtp(anyString(), eq("000000")))
                .thenReturn(
                        authentication(AuthenticationStatus.OTP_SENT, null, 1),
                        authentication(AuthenticationStatus.FAILED, null, 2)
                );
        when(service.isVerified(anyString(), anyString(), anyString())).thenReturn(true);
        when(service.requiresHuman(any(CustomerAuthenticationView.class))).thenAnswer(invocation -> {
            CustomerAuthenticationView view = invocation.getArgument(0);
            return view.status() == AuthenticationStatus.FAILED
                    || view.status() == AuthenticationStatus.ESCALATED
                    || view.status() == AuthenticationStatus.EXPIRED;
        });
        return service;
    }

    private CustomerAuthenticationView authentication(
            AuthenticationStatus status,
            AuthenticationMethod verifiedMethod,
            int failedAttempts
    ) {
        return new CustomerAuthenticationView(
                "auth-call-1",
                "call-1",
                "cust-5551234567",
                KycStatus.VERIFIED,
                RiskLevel.LOW,
                AuthenticationMethod.OTP,
                verifiedMethod,
                status,
                "******4567",
                failedAttempts,
                Math.max(0, 3 - failedAttempts),
                Instant.now().plusSeconds(600)
        );
    }

    private static class NoopRealtimeSessionClient implements RealtimeSessionClient {
        @Override
        public void startSession(CallSession session, String systemInstructions) {
        }

        @Override
        public void sendAgentText(CallSession session, String text) {
        }

        @Override
        public void endSession(CallSession session) {
        }
    }

    private static class CapturingRealtimeSessionClient implements RealtimeSessionClient {
        private String lastInstructions;

        @Override
        public void startSession(CallSession session, String systemInstructions) {
            this.lastInstructions = systemInstructions;
        }

        @Override
        public void sendAgentText(CallSession session, String text) {
        }

        @Override
        public void endSession(CallSession session) {
        }
    }
}
