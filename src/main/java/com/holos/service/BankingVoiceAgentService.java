package com.holos.service;

import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentDefinitionRepository;
import com.holos.agent.AgentType;
import com.holos.agent.AgentVersion;
import com.holos.agent.AgentVersionRepository;
import com.holos.agent.DynamicVariableInterpolator;
import com.holos.agent.AgentVersionStatus;
import com.holos.agent.AgentVersionTrafficRouter;
import com.holos.bankapi.BankApiException;
import com.holos.auth.AuthenticationStatus;
import com.holos.auth.CustomerAuthenticationException;
import com.holos.auth.CustomerAuthenticationView;
import com.holos.domain.AgentTurn;
import com.holos.domain.CallIntent;
import com.holos.domain.CallSession;
import com.holos.domain.CallSessionSnapshot;
import com.holos.domain.ConversationMemory;
import com.holos.domain.CustomerVerification;
import com.holos.domain.EscalationReason;
import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import com.holos.handoff.HandoffChannel;
import com.holos.handoff.HumanHandoffService;
import com.holos.flagging.CallFlagPolicyService;
import com.holos.knowledgebase.KnowledgeBaseFallbackGateway;
import com.holos.metering.UsageComponent;
import com.holos.metering.UsageEvent;
import com.holos.metering.UsageRecorder;
import com.holos.observability.OperationalMetrics;
import com.holos.config.AgentProperties;
import com.holos.orchestration.LanguageDetector;
import com.holos.orchestration.OrchestrationDecision;
import com.holos.orchestration.OrchestrationPipeline;
import com.holos.orchestration.SentimentAnalyzer;
import com.holos.orchestration.inference.DisabledIntentInferencePort;
import com.holos.orchestration.inference.IntentInferenceGateway;
import com.holos.postcall.PostCallAnalysisRunner;
import com.holos.qa.QaRunner;
import com.holos.realtime.RealtimeSessionClient;
import com.holos.sessions.CallSessionPersistence;
import com.holos.tools.ToolAuthLevel;
import com.holos.workflow.LifecycleConversationRouter;
import com.holos.workflow.LifecycleWorkflow;
import com.holos.workflow.WorkflowResult;
import com.holos.workflow.WorkflowStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;

@Service
public class BankingVoiceAgentService {

    private static final Logger log = LoggerFactory.getLogger(BankingVoiceAgentService.class);

    private static final int COMPLETED_SESSION_HISTORY_LIMIT = 200;

    private final CustomerAuthService customerAuthService;
    private final IntentClassifier intentClassifier;
    private final PolicyGuardrailService policyGuardrailService;
    private final TranscriptRedactor transcriptRedactor;
    private final PromptPolicyService promptPolicyService;
    private final WorkflowToolRouter workflowToolRouter;
    private final RealtimeSessionClient realtimeSessionClient;
    private final CallSessionPersistence callSessionPersistence;
    private final OperationalMetrics operationalMetrics;
    private final ConfirmationInterpreter confirmationInterpreter = new ConfirmationInterpreter();
    private final OrchestrationPipeline orchestrationPipeline;
    private final HumanHandoffService humanHandoffService;
    private final LifecycleConversationRouter lifecycleRouter;
    private final AgentProperties agentProperties;
    private final UsageRecorder usageRecorder;
    private final EventPublisher eventPublisher;
    private final PostCallAnalysisRunner postCallAnalysisRunner;
    private final QaRunner qaRunner;
    private final CallFlagPolicyService callFlagPolicyService;
    private final AgentDefinitionRepository agentDefinitionRepository;
    private final AgentVersionRepository agentVersionRepository;
    private final KnowledgeBaseFallbackGateway knowledgeBaseFallbackGateway;
    private final AgentVersionTrafficRouter trafficRouter;
    private final Map<String, CallSession> sessions = new ConcurrentHashMap<>();
    private final Deque<CallSessionSnapshot> completedSessions = new ConcurrentLinkedDeque<>();

    public BankingVoiceAgentService(
            CustomerAuthService customerAuthService,
            IntentClassifier intentClassifier,
            PolicyGuardrailService policyGuardrailService,
            TranscriptRedactor transcriptRedactor,
            PromptPolicyService promptPolicyService,
            WorkflowToolRouter workflowToolRouter,
            RealtimeSessionClient realtimeSessionClient
    ) {
        this(
                customerAuthService,
                intentClassifier,
                policyGuardrailService,
                transcriptRedactor,
                promptPolicyService,
                workflowToolRouter,
                realtimeSessionClient,
                CallSessionPersistence.noop(),
                null,
                new OrchestrationPipeline(
                        new SafetyHazardDetector(),
                        intentClassifier,
                        policyGuardrailService,
                        new LanguageDetector(),
                        new SentimentAnalyzer(),
                        new IntentInferenceGateway(
                                new DisabledIntentInferencePort(),
                                new AgentProperties()
                        )
                ),
                null,
                new AgentProperties(),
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

    @Autowired
    public BankingVoiceAgentService(
            CustomerAuthService customerAuthService,
            IntentClassifier intentClassifier,
            PolicyGuardrailService policyGuardrailService,
            TranscriptRedactor transcriptRedactor,
            PromptPolicyService promptPolicyService,
            WorkflowToolRouter workflowToolRouter,
            RealtimeSessionClient realtimeSessionClient,
            CallSessionPersistence callSessionPersistence,
            OperationalMetrics operationalMetrics,
            OrchestrationPipeline orchestrationPipeline,
            HumanHandoffService humanHandoffService,
            AgentProperties agentProperties,
            LifecycleConversationRouter lifecycleRouter,
            UsageRecorder usageRecorder,
            EventPublisher eventPublisher,
            PostCallAnalysisRunner postCallAnalysisRunner,
            QaRunner qaRunner,
            CallFlagPolicyService callFlagPolicyService,
            AgentDefinitionRepository agentDefinitionRepository,
            AgentVersionRepository agentVersionRepository,
            KnowledgeBaseFallbackGateway knowledgeBaseFallbackGateway,
            AgentVersionTrafficRouter trafficRouter
    ) {
        this.customerAuthService = customerAuthService;
        this.intentClassifier = intentClassifier;
        this.policyGuardrailService = policyGuardrailService;
        this.transcriptRedactor = transcriptRedactor;
        this.promptPolicyService = promptPolicyService;
        this.workflowToolRouter = workflowToolRouter;
        this.realtimeSessionClient = realtimeSessionClient;
        this.callSessionPersistence = callSessionPersistence;
        this.operationalMetrics = operationalMetrics;
        this.orchestrationPipeline = orchestrationPipeline;
        this.humanHandoffService = humanHandoffService;
        this.agentProperties = agentProperties;
        this.lifecycleRouter = lifecycleRouter;
        this.usageRecorder = usageRecorder;
        this.eventPublisher = eventPublisher;
        this.postCallAnalysisRunner = postCallAnalysisRunner;
        this.qaRunner = qaRunner;
        this.callFlagPolicyService = callFlagPolicyService;
        this.agentDefinitionRepository = agentDefinitionRepository;
        this.agentVersionRepository = agentVersionRepository;
        this.knowledgeBaseFallbackGateway = knowledgeBaseFallbackGateway;
        this.trafficRouter = trafficRouter;
    }

    public CallSession startSession(String sessionId, String callerPhoneNumber) {
        return startSession(sessionId, callerPhoneNumber, "", "VOICE");
    }

    public CallSession startSession(
            String sessionId,
            String callerPhoneNumber,
            String deviceId,
            String channel
    ) {
        return startSession(sessionId, callerPhoneNumber, deviceId, channel, CallSession.DEFAULT_TENANT_ID);
    }

    public CallSession startSession(
            String sessionId,
            String callerPhoneNumber,
            String deviceId,
            String channel,
            String tenantId
    ) {
        return startSession(sessionId, callerPhoneNumber, deviceId, channel, tenantId, null);
    }

    /** {@code agentId} is the external {@code AgentDefinition.agentId} resolved by
     * {@code InboundCallRoutingService} from the dialed number, or null when the number is unbound
     * (or this is the browser demo / no number was involved at all) -- in which case this falls
     * back to {@link PromptPolicyService}'s platform-default prompt exactly as before. */
    public CallSession startSession(
            String sessionId,
            String callerPhoneNumber,
            String deviceId,
            String channel,
            String tenantId,
            String agentId
    ) {
        CallSession session = new CallSession(sessionId, callerPhoneNumber, tenantId);
        session.setChannel(channel);
        session.setAgentId(agentId);
        try {
            CustomerAuthenticationView authentication = customerAuthService.startCallAuthentication(
                    sessionId,
                    callerPhoneNumber,
                    deviceId == null ? "" : deviceId,
                    channel == null || channel.isBlank() ? "VOICE" : channel
            );
            session.updateAuthentication(authentication);
            if (customerAuthService.requiresHuman(authentication)) {
                session.requireEscalation(EscalationReason.POLICY_BLOCKED);
                recordEscalation(EscalationReason.POLICY_BLOCKED);
            }
        } catch (BankApiException exception) {
            session.requireEscalation(EscalationReason.POLICY_BLOCKED);
            recordEscalation(EscalationReason.POLICY_BLOCKED);
        }
        session.remember("Call started");
        sessions.put(sessionId, session);
        callSessionPersistence.saveActive(session);
        notifyRealtimeStart(session, resolveSystemInstructions(session, agentId));
        return session;
    }

    /** A tenant's own {@code SINGLE_PROMPT} {@code PRODUCTION} agent version fully replaces the
     * platform-default banking prompt -- it is not blended with it, since a tenant's agent defines
     * its own behaviour rather than inheriting Holos's demo-bank persona. {@code CONVERSATION_FLOW}
     * agents are deliberately not handled here: {@code FlowGraphInterpreter}/{@code
     * ConversationFlowRunner} have no connection to the speech-to-speech realtime pipeline today
     * (only to the text-based browser demo protocol), so running a live phone call from a graph
     * would mean pretending an execution path exists that doesn't -- a real, separate gap, not
     * silently faked here. Any resolution failure (no such agent, no production version, wrong
     * type) falls back to the platform default rather than failing the call. */
    private String resolveSystemInstructions(CallSession session, String agentId) {
        if (agentId != null && !agentId.isBlank() && agentDefinitionRepository != null && agentVersionRepository != null) {
            Optional<AgentDefinition> definition =
                    agentDefinitionRepository.findByAgentIdAndTenantId(agentId, session.getTenantId());
            if (definition.isPresent()) {
                List<AgentVersion> eligible = agentVersionRepository
                        .findByAgentDefinitionAndStatus(definition.get(), AgentVersionStatus.PRODUCTION)
                        .stream()
                        .filter(version -> version.getAgentType() == AgentType.SINGLE_PROMPT)
                        .filter(version -> version.getPromptText() != null && !version.getPromptText().isBlank())
                        .toList();
                // More than one PRODUCTION SINGLE_PROMPT version is an A/B split, not an accident
                // of query order — see AgentVersionTrafficRouter's own javadoc. Bucketed by this
                // call's own session id so the same call always resolves to the same version.
                Optional<AgentVersion> production = trafficRouter == null
                        ? eligible.stream().findFirst()
                        : trafficRouter.select(eligible, session.getSessionId());
                if (production.isPresent()) {
                    session.setAgentVersionId(production.get().getVersionId());
                    session.setLlmModel(production.get().getLlmModel());
                    log.info(
                            "Using tenant agent's PRODUCTION prompt for session={} tenant={} agent={} version={}",
                            session.getSessionId(), session.getTenantId(), agentId, production.get().getVersionId()
                    );
                    // {{key}} interpolation against this version's own default dynamic variables --
                    // see DynamicVariableInterpolator's own javadoc for why this only ever
                    // substitutes a default, never a live per-call value.
                    return DynamicVariableInterpolator.interpolate(
                            production.get().getPromptText(), production.get().getDefaultDynamicVariablesJson());
                }
                log.warn(
                        "No PRODUCTION SINGLE_PROMPT version found for agent {} (tenant {}); "
                                + "falling back to the platform default prompt",
                        agentId, session.getTenantId()
                );
            }
        }
        return promptPolicyService.policyFor(session).systemInstructions();
    }

    public AgentTurn handleCustomerUtterance(String sessionId, String utterance) {
        CallSession session = sessionOrStart(sessionId);
        String redactedUtterance = transcriptRedactor.redact(utterance);
        session.appendRedactedTranscript("customer", redactedUtterance);

        // One typed decision per turn. Safety hazards short-circuit inside the pipeline, so this
        // stays ahead of any pending confirmation: an emergency overrides whatever we were doing.
        // TODO: tenant default language should be resolved once at session start rather than being
        // left null here; the same applies to WorkflowToolRouter.industryForSession.
        OrchestrationDecision decision = orchestrationPipeline.decide(session, redactedUtterance, null);
        // Captured unconditionally, before any branch below returns, so live call monitoring sees
        // every turn's read regardless of which path the turn actually takes.
        session.updateSentiment(decision.sentiment());
        session.setConfidence(decision.confidence());
        if (callFlagPolicyService != null) {
            callFlagPolicyService.evaluate(session);
        }

        if (decision.isSafetyHazard()) {
            return handleSafetyHazard(session, decision.safetyHazard());
        }

        if (session.getPendingConfirmationIntent() != null) {
            return handleConfirmationReply(session, redactedUtterance);
        }

        // A workflow asked for something and this turn is the answer. Safety already short-circuited
        // above; an explicit request for a person must still win, or "get me a human" would be
        // captured as a meter reading.
        if (session.getAwaitingSlot() != null) {
            if (decision.intent() == CallIntent.HUMAN_ESCALATION) {
                session.clearWorkflowRun();
            } else {
                Optional<LifecycleWorkflow> resumed = lifecycleRouter.resume(session);
                String slotName = session.getAwaitingSlot();
                // The transcript keeps the redacted text; only the slot sees raw words, and only
                // through the workflow's own bounded extractor.
                String value = resumed
                        .flatMap(workflow -> workflow.extractSlotValue(slotName, utterance, session.getTenantId()))
                        .orElse(redactedUtterance);
                session.captureSlot(slotName, value);
                if (resumed.isPresent()) {
                    return runLifecycleWorkflow(session, resumed.get(), session.getCurrentIntent());
                }
            }
        }

        CallIntent intent = decision.intent();
        session.setCurrentIntent(intent);
        if (operationalMetrics != null) {
            operationalMetrics.recordIntent(session.getTenantId(), intent, decision.confidence());
        }

        EscalationReason reason = decision.escalationReason();
        if (reason != null) {
            session.requireEscalation(reason);
            escalateToHuman(session, reason);
            String message = escalationMessage(reason);
            session.appendRedactedTranscript("agent", message);
            callSessionPersistence.saveActive(session);
            notifyRealtimeText(session, message);
            return new AgentTurn(message, session.getCurrentIntent(), true, reason, "human_handoff", null, session.memorySummary());
        }

        if (decision.verificationRequired()
                && session.getVerification() != CustomerVerification.VERIFIED) {
            session.rememberPendingWorkflowInput(redactedUtterance);
            return authenticationRequiredTurn(session, intent);
        }

        if (decision.verificationRequired()) {
            return executeWorkflow(session, intent, redactedUtterance);
        }

        if (lifecycleRouter != null) {
            Optional<LifecycleWorkflow> workflow = lifecycleRouter.resolve(session, intent);
            if (workflow.isPresent()) {
                return runLifecycleWorkflow(session, workflow.get(), intent);
            }
        }

        String response = intent == CallIntent.GENERAL_SUPPORT
                ? generalSupportResponse(session, redactedUtterance)
                : responseFor(session, intent);
        session.appendRedactedTranscript("agent", response);
        callSessionPersistence.saveActive(session);
        notifyRealtimeText(session, response);
        // Some of these replies promise a transfer. Saying so without setting the flag would leave
        // the caller waiting for a specialist who was never summoned, so the promise and the
        // escalation are decided together rather than in two places that can drift apart.
        EscalationReason fallbackReason = fallbackEscalationReason(intent);
        return new AgentTurn(response, intent, fallbackReason != null, fallbackReason,
                null, null, session.memorySummary());
    }

    /**
     * Why a fallback reply escalates, or null when it is simply an answer.
     *
     * <p>The utilities intents reach here only when the tenant has not enabled that workflow. The
     * caller asked for something real that this deployment does not automate, so the only honest
     * outcome is a person.
     */
    private EscalationReason fallbackEscalationReason(CallIntent intent) {
        return switch (intent) {
            case OUTAGE_REPORT, OUTAGE_STATUS, METER_READING, BILL_ENQUIRY -> EscalationReason.POLICY_BLOCKED;
            case FRAUD_REPORT, HUMAN_ESCALATION -> EscalationReason.FRAUD_OR_DISPUTE;
            case BALANCE_INQUIRY, CARD_BLOCK, LOAN_STATUS, BILL_PAYMENT -> EscalationReason.HIGH_RISK_FINANCIAL_ACTION;
            case BRANCH_OR_ATM, GENERAL_SUPPORT -> null;
        };
    }

    public Optional<CallSession> findSession(String sessionId) {
        CallSession local = sessions.get(sessionId);
        if (local != null) {
            return Optional.of(local);
        }
        Optional<CallSession> persisted = callSessionPersistence.findActive(sessionId);
        persisted.ifPresent(session -> sessions.put(sessionId, session));
        return persisted;
    }

    public AgentTurn handleSecureOtp(String sessionId, String otpCode) {
        CallSession session = sessionOrStart(sessionId);
        if (session.getAuthenticationSessionId() == null) {
            return authenticationFailedTurn(session);
        }
        try {
            CustomerAuthenticationView authentication = customerAuthService.verifyOtp(
                    session.getAuthenticationSessionId(),
                    otpCode
            );
            session.updateAuthentication(authentication);
            if (authentication.status() == AuthenticationStatus.VERIFIED) {
                Optional<LifecycleWorkflow> resumed = lifecycleRouter == null
                        ? Optional.empty()
                        : lifecycleRouter.resume(session);
                if (resumed.isPresent()) {
                    return runLifecycleWorkflow(session, resumed.get(), session.getCurrentIntent());
                }
                String pendingInput = session.getPendingWorkflowInput() == null
                        ? ""
                        : session.getPendingWorkflowInput();
                return executeWorkflow(session, session.getCurrentIntent(), pendingInput);
            }
            if (customerAuthService.requiresHuman(authentication)) {
                return authenticationFailedTurn(session);
            }
            String message = "That code could not be verified. "
                    + authentication.remainingAttempts()
                    + " attempt(s) remain. Please enter the new code using the secure keypad.";
            session.appendRedactedTranscript("agent", message);
            callSessionPersistence.saveActive(session);
            notifyRealtimeText(session, message);
            return new AgentTurn(
                    message,
                    session.getCurrentIntent(),
                    false,
                    null,
                    null,
                    null,
                    session.memorySummary()
            );
        } catch (BankApiException exception) {
            return bankServiceUnavailable(session);
        } catch (CustomerAuthenticationException exception) {
            return authenticationFailedTurn(session);
        }
    }

    public AgentTurn handleVoiceBiometricAssertion(String sessionId, String assertionToken) {
        CallSession session = sessionOrStart(sessionId);
        if (session.getAuthenticationSessionId() == null) {
            return authenticationFailedTurn(session);
        }
        try {
            CustomerAuthenticationView authentication = customerAuthService.verifyVoiceBiometric(
                    session.getAuthenticationSessionId(),
                    assertionToken
            );
            session.updateAuthentication(authentication);
            if (authentication.status() == AuthenticationStatus.VERIFIED) {
                Optional<LifecycleWorkflow> resumed = lifecycleRouter == null
                        ? Optional.empty()
                        : lifecycleRouter.resume(session);
                if (resumed.isPresent()) {
                    return runLifecycleWorkflow(session, resumed.get(), session.getCurrentIntent());
                }
                String pendingInput = session.getPendingWorkflowInput() == null
                        ? ""
                        : session.getPendingWorkflowInput();
                return executeWorkflow(session, session.getCurrentIntent(), pendingInput);
            }
            if (customerAuthService.requiresHuman(authentication)) {
                return authenticationFailedTurn(session);
            }
            String message = "Voice verification was not confirmed. "
                    + "Use the secure OTP option or stay on the line for a specialist.";
            session.appendRedactedTranscript("agent", message);
            callSessionPersistence.saveActive(session);
            notifyRealtimeText(session, message);
            return new AgentTurn(
                    message,
                    session.getCurrentIntent(),
                    false,
                    null,
                    null,
                    null,
                    session.memorySummary()
            );
        } catch (BankApiException exception) {
            return bankServiceUnavailable(session);
        } catch (CustomerAuthenticationException exception) {
            return authenticationFailedTurn(session);
        }
    }

    public Optional<ConversationMemory> findMemory(String sessionId) {
        return findSession(sessionId).map(ConversationMemory::from);
    }

    public List<CallSessionSnapshot> activeSessionSnapshots() {
        Map<String, CallSessionSnapshot> snapshots = new ConcurrentHashMap<>();
        callSessionPersistence.activeSnapshots().forEach(snapshot -> snapshots.put(snapshot.sessionId(), snapshot));
        sessions.values().stream()
                .map(CallSessionSnapshot::active)
                .forEach(snapshot -> snapshots.put(snapshot.sessionId(), snapshot));
        return snapshots.values().stream()
                .sorted(Comparator.comparing(CallSessionSnapshot::startedAt).reversed())
                .toList();
    }

    public List<CallSessionSnapshot> completedSessionSnapshots() {
        Map<String, CallSessionSnapshot> snapshots = new ConcurrentHashMap<>();
        callSessionPersistence.completedSnapshots(COMPLETED_SESSION_HISTORY_LIMIT)
                .forEach(snapshot -> snapshots.put(snapshot.sessionId(), snapshot));
        completedSessions.forEach(snapshot -> snapshots.put(snapshot.sessionId(), snapshot));
        return snapshots.values().stream()
                .sorted(Comparator.comparing(CallSessionSnapshot::startedAt).reversed())
                .limit(COMPLETED_SESSION_HISTORY_LIMIT)
                .toList();
    }

    public void endSession(String sessionId) {
        CallSession session = sessions.remove(sessionId);
        if (session != null) {
            Instant endedAt = Instant.now();
            recordCompletedSession(session);
            callSessionPersistence.complete(session, endedAt);
            if (operationalMetrics != null) {
                operationalMetrics.recordHandlingTime(
                        session.getTenantId(),
                        session.getStartedAt(),
                        endedAt,
                        session.getCurrentIntent(),
                        session.isEscalationRequired()
                );
            }
            // Chat sessions record no usage event at all here, deliberately: there is no metered
            // component for text conversations yet (UsageComponent has no CHAT/MESSAGING entry), and
            // billing one as VOICE_INFRA minutes would charge a real tenant for infrastructure it
            // never used, not just a rounding gap. A real chat usage component is Stage 8 billing
            // work, named here rather than approximated.
            if (usageRecorder != null && !session.isChatChannel()) {
                usageRecorder.record(UsageEvent.minutes(
                        session.getTenantId(),
                        session.getSessionId(),
                        UsageComponent.VOICE_INFRA,
                        callMinutes(session.getStartedAt(), endedAt),
                        endedAt
                ));
            }
            if (eventPublisher != null) {
                eventPublisher.publish(callCompletedEvent(session, endedAt));
            }
            if (postCallAnalysisRunner != null) {
                postCallAnalysisRunner.runForCompletedCall(session.getTenantId(), session.getSessionId());
            }
            if (qaRunner != null) {
                qaRunner.runForCompletedCall(
                        session.getTenantId(), session.getSessionId(), Duration.between(session.getStartedAt(), endedAt));
            }
            notifyRealtimeEnd(session);
        }
    }

    /**
     * The one durable, fan-out-able signal that a call ended — Stage 4's post-call analysis and AI
     * QA consumers key off this rather than polling {@code call_sessions}. Live call monitoring
     * does not: it concerns *in-progress* calls, so it reads {@link #findSession} while a call is
     * still active, not this end-of-call event — a correction to what this javadoc claimed before
     * live monitoring was actually built and the claim was checked against what it turned out to
     * need. The transcript is deliberately not carried in this event's payload: consumers look it
     * up from {@code call_transcript_entries} by session id, the same "audit events fan out with
     * different retention than the session store" reasoning {@code HumanHandoffService.publish}
     * already states for why its own payload excludes the transcript.
     */
    private DomainEvent callCompletedEvent(CallSession session, Instant endedAt) {
        Map<String, String> payload = new HashMap<>();
        payload.put("durationSeconds", String.valueOf(Duration.between(session.getStartedAt(), endedAt).toSeconds()));
        payload.put("intent", String.valueOf(session.getCurrentIntent()));
        payload.put("escalationRequired", String.valueOf(session.isEscalationRequired()));
        payload.put("verification", String.valueOf(session.getVerification()));
        if (session.getEscalationReason() != null) {
            payload.put("escalationReason", session.getEscalationReason().name());
        }
        return DomainEvent.forTenant("CallCompleted", session.getSessionId(), session.getTenantId(), payload);
    }

    /** Fractional minutes, to the ledger's own precision, so a 40-second call bills as 0.667 not 0. */
    private BigDecimal callMinutes(Instant startedAt, Instant endedAt) {
        return BigDecimal.valueOf(Duration.between(startedAt, endedAt).toMillis())
                .divide(BigDecimal.valueOf(60_000), 6, RoundingMode.HALF_UP);
    }

    public PromptPolicy promptPolicy(String sessionId) {
        return promptPolicyService.policyFor(sessionOrStart(sessionId));
    }

    private CallSession sessionOrStart(String sessionId) {
        CallSession session = sessions.get(sessionId);
        if (session != null) {
            return session;
        }
        return startSession(sessionId, "unknown");
    }

    /**
     * Every reply path in this class calls one of these three instead of {@code realtimeSessionClient}
     * directly, so a {@link CallSession#isChatChannel()} session — text in, text out over plain
     * HTTP, no telephony or media-runtime transport on the other end — never drives a real
     * realtime/TTS provider for a session that has no audio destination to send to. Voice sessions
     * see no behavior change: {@code realtimeSessionClient} still runs on every turn exactly as
     * before.
     */
    private void notifyRealtimeStart(CallSession session, String systemInstructions) {
        if (!session.isChatChannel()) {
            realtimeSessionClient.startSession(session, systemInstructions);
        }
    }

    private void notifyRealtimeText(CallSession session, String text) {
        if (!session.isChatChannel()) {
            realtimeSessionClient.sendAgentText(session, text);
        }
    }

    private void notifyRealtimeEnd(CallSession session) {
        if (!session.isChatChannel()) {
            realtimeSessionClient.endSession(session);
        }
    }

    /** {@code GENERAL_SUPPORT}'s response, tried through {@link KnowledgeBaseFallbackGateway} first
     * -- a tenant's own knowledge base, if one is configured and real retrieval actually finds
     * relevant content, answers in place of the generic canned line below. Deliberately scoped to
     * this one intent, not every fallthrough {@link #responseFor} handles: {@code GENERAL_SUPPORT}
     * is the one intent {@code IntentInferenceGateway}'s own model-ineligible-intents list would
     * also allow a model to touch, never {@code CARD_BLOCK}/{@code BILL_PAYMENT}/{@code
     * FRAUD_REPORT} or a workflow-pending case that merely fell through with no workflow enabled. */
    private String generalSupportResponse(CallSession session, String redactedUtterance) {
        if (knowledgeBaseFallbackGateway != null) {
            Optional<String> generated = knowledgeBaseFallbackGateway.answer(session.getTenantId(), redactedUtterance);
            if (generated.isPresent()) {
                return generated.get();
            }
        }
        return responseFor(session, CallIntent.GENERAL_SUPPORT);
    }

    private String responseFor(CallSession session, CallIntent intent) {
        return switch (intent) {
            case BRANCH_OR_ATM -> "I can help find a nearby branch or ATM using your city or postal code.";
            case GENERAL_SUPPORT -> "I can help with balances, cards, loans, branch information, and safe escalation to a banker.";
            case BALANCE_INQUIRY, CARD_BLOCK, LOAN_STATUS, BILL_PAYMENT -> "This request needs a verified banking workflow.";
            // Lifecycle-backed intents are handled before this fallback is reached; the message
            // only appears if a workflow was expected for the tenant's industry and none matched.
            case OUTAGE_REPORT, OUTAGE_STATUS, METER_READING, BILL_ENQUIRY ->
                    "I can help with that, but it is not enabled for this account yet. "
                            + "Let me connect you with a specialist.";
            case FRAUD_REPORT, HUMAN_ESCALATION -> escalationMessage(EscalationReason.FRAUD_OR_DISPUTE);
        };
    }

    private CallIntent intentForTurn(CallSession session, IntentDetection detection) {
        return detection.intent();
    }

    private AgentTurn authenticationRequiredTurn(CallSession session, CallIntent intent) {
        AuthenticationStatus status = session.getAuthenticationStatus();
        if (status == null
                || status == AuthenticationStatus.ESCALATED
                || status == AuthenticationStatus.FAILED
                || status == AuthenticationStatus.EXPIRED) {
            return authenticationFailedTurn(session);
        }

        try {
            if (status == AuthenticationStatus.OTP_REQUIRED) {
                CustomerAuthenticationView authentication = customerAuthService.requestOtp(
                        session.getAuthenticationSessionId(),
                        intent.name()
                );
                session.updateAuthentication(authentication);
                status = authentication.status();
            }
        } catch (BankApiException exception) {
            return bankServiceUnavailable(session);
        } catch (CustomerAuthenticationException exception) {
            return authenticationFailedTurn(session);
        }

        String message;
        if (status == AuthenticationStatus.OTP_SENT) {
            message = "I sent a one-time code to "
                    + session.getMaskedOtpDestination()
                    + ". Enter the six digits using the secure keypad. Do not say the code aloud.";
        } else if (status == AuthenticationStatus.BIOMETRIC_REQUIRED) {
            message = "Voice verification is required for this call. "
                    + "You may also use the secure OTP option.";
        } else {
            return authenticationFailedTurn(session);
        }
        session.appendRedactedTranscript("agent", message);
        callSessionPersistence.saveActive(session);
        notifyRealtimeText(session, message);
        return new AgentTurn(message, intent, false, null, null, null, session.memorySummary());
    }

    private AgentTurn executeWorkflow(
            CallSession session,
            CallIntent intent,
            String redactedUtterance
    ) {
        ToolCallResult result;
        try {
            result = workflowToolRouter.route(session, intent, redactedUtterance);
        } catch (BankApiException exception) {
            return bankServiceUnavailable(session);
        }
        if (intent == CallIntent.CARD_BLOCK && operationalMetrics != null) {
            operationalMetrics.recordCardBlock(session.getTenantId(), result.success());
        }
        if (result.isConfirmationRequired()) {
            // Authorized, but the customer has not consented yet. Ask and wait: nothing executes
            // on this turn.
            session.awaitConfirmation(intent, redactedUtterance);
            String prompt = result.userMessage();
            session.appendRedactedTranscript("agent", prompt);
            callSessionPersistence.saveActive(session);
            notifyRealtimeText(session, prompt);
            return new AgentTurn(prompt, intent, false, null, null, null, session.memorySummary());
        }

        String message = result.userMessage();
        if (result.executed()) {
            session.recordToolResult(result.toolName(), result.referenceId());
            session.clearPendingWorkflowInput();
            session.clearPendingConfirmation();
        }
        session.appendRedactedTranscript("agent", message);
        callSessionPersistence.saveActive(session);
        notifyRealtimeText(session, message);
        return new AgentTurn(
                message,
                intent,
                false,
                null,
                result.toolName(),
                result.referenceId(),
                session.memorySummary()
        );
    }

    private AgentTurn authenticationFailedTurn(CallSession session) {
        session.requireEscalation(EscalationReason.VERIFICATION_FAILED);
        escalateToHuman(session, EscalationReason.VERIFICATION_FAILED);
        if (operationalMetrics != null) {
            operationalMetrics.recordVerificationFailure("step_up", "handoff");
        }
        String message = "I could not verify the account safely, "
                + "so I will connect you with a customer care specialist.";
        session.appendRedactedTranscript("agent", message);
        callSessionPersistence.saveActive(session);
        notifyRealtimeText(session, message);
        return new AgentTurn(
                message,
                CallIntent.HUMAN_ESCALATION,
                true,
                EscalationReason.VERIFICATION_FAILED,
                "human_handoff",
                null,
                session.memorySummary()
        );
    }

    /**
     * Reads the customer's reply to a confirmation prompt. Only an unambiguous affirmative unlocks
     * the action; anything unclear re-asks once and then hands to a human rather than assuming
     * consent.
     */
    private AgentTurn handleConfirmationReply(CallSession session, String redactedUtterance) {
        CallIntent intent = session.getPendingConfirmationIntent();
        String replayInput = session.getPendingConfirmationInput();

        return switch (confirmationInterpreter.interpret(redactedUtterance)) {
            case AFFIRMATIVE -> {
                session.confirmPendingAction();
                Optional<LifecycleWorkflow> resumed = lifecycleRouter == null
                        ? Optional.empty()
                        : lifecycleRouter.resume(session);
                yield resumed.isPresent()
                        ? runLifecycleWorkflow(session, resumed.get(), intent)
                        : executeWorkflow(session, intent, replayInput);
            }
            case NEGATIVE -> {
                session.clearPendingConfirmation();
                session.clearPendingWorkflowInput();
                session.clearWorkflowRun();
                String message = "No problem, I have not made that change. Is there anything else I can help with?";
                session.appendRedactedTranscript("agent", message);
                callSessionPersistence.saveActive(session);
                notifyRealtimeText(session, message);
                yield new AgentTurn(message, intent, false, null, null, null, session.memorySummary());
            }
            case UNCLEAR -> {
                session.clearPendingConfirmation();
                session.requireEscalation(EscalationReason.LOW_CONFIDENCE);
                escalateToHuman(session, EscalationReason.LOW_CONFIDENCE);
                String message = escalationMessage(EscalationReason.LOW_CONFIDENCE);
                session.appendRedactedTranscript("agent", message);
                callSessionPersistence.saveActive(session);
                notifyRealtimeText(session, message);
                yield new AgentTurn(
                        message,
                        CallIntent.HUMAN_ESCALATION,
                        true,
                        EscalationReason.LOW_CONFIDENCE,
                        "human_handoff",
                        null,
                        session.memorySummary()
                );
            }
        };
    }

    /**
     * Runs a lifecycle workflow and turns its result into a spoken turn.
     *
     * <p>Each non-terminal status parks the conversation in the state that status describes, so the
     * next thing the customer says is interpreted correctly: a missing slot means the next utterance
     * is the answer, and a pending confirmation means it is a yes or no.
     */
    private AgentTurn runLifecycleWorkflow(CallSession session, LifecycleWorkflow workflow, CallIntent intent) {
        session.setCurrentIntent(intent);

        // Verify before collecting, not after. The executor asks for missing input first, which is
        // right for a programmatic caller but wrong on a phone call: it would ask the customer for
        // a meter reading and only then discover they need an OTP, discarding what they just said.
        if (requiresVerifiedCustomer(workflow)
                && session.getVerification() != CustomerVerification.VERIFIED) {
            session.beginWorkflowRun(workflow.workflowKey());
            session.rememberPendingWorkflowInput(workflow.workflowKey());
            return authenticationRequiredTurn(session, intent);
        }

        WorkflowResult result = lifecycleRouter.run(session, workflow);

        switch (result.status()) {
            case NEEDS_INPUT -> session.awaitSlot(result.missingSlots().get(0));
            case NEEDS_CONFIRMATION -> session.awaitConfirmation(intent, workflow.workflowKey());
            case NEEDS_VERIFICATION -> {
                session.rememberPendingWorkflowInput(workflow.workflowKey());
                return authenticationRequiredTurn(session, intent);
            }
            case COMPLETED, REJECTED, HANDED_OFF -> {
                if (result.reference() != null) {
                    session.recordToolResult(workflow.workflowKey(), result.reference());
                }
                session.clearWorkflowRun();
                session.clearPendingConfirmation();
            }
        }

        if (result.status() == WorkflowStatus.HANDED_OFF) {
            session.requireEscalation(EscalationReason.POLICY_BLOCKED);
            escalateToHuman(session, EscalationReason.POLICY_BLOCKED);
        }

        String message = result.spokenMessage();
        session.appendRedactedTranscript("agent", message);
        callSessionPersistence.saveActive(session);
        notifyRealtimeText(session, message);

        boolean escalated = result.status() == WorkflowStatus.HANDED_OFF;
        return new AgentTurn(
                message,
                escalated ? CallIntent.HUMAN_ESCALATION : intent,
                escalated,
                escalated ? EscalationReason.POLICY_BLOCKED : null,
                result.status() == WorkflowStatus.COMPLETED ? workflow.workflowKey() : null,
                result.reference(),
                session.memorySummary()
        );
    }

    private boolean requiresVerifiedCustomer(LifecycleWorkflow workflow) {
        ToolAuthLevel required = workflow.requiredAuthLevel();
        return required == ToolAuthLevel.VERIFIED || required == ToolAuthLevel.STEP_UP;
    }

    private AgentTurn handleSafetyHazard(CallSession session, SafetyHazardMatch hazard) {
        session.setCurrentIntent(CallIntent.HUMAN_ESCALATION);
        session.requireEscalation(EscalationReason.SAFETY_HAZARD);
        escalateToHuman(session, EscalationReason.SAFETY_HAZARD);
        String message = hazard.scriptedGuidance();
        session.appendRedactedTranscript("agent", message);
        callSessionPersistence.saveActive(session);
        notifyRealtimeText(session, message);
        return new AgentTurn(
                message,
                CallIntent.HUMAN_ESCALATION,
                true,
                EscalationReason.SAFETY_HAZARD,
                "safety_escalation",
                hazard.category().name(),
                session.memorySummary()
        );
    }

    private String escalationMessage(EscalationReason reason) {
        return switch (reason) {
            case CUSTOMER_REQUESTED_AGENT -> "I will connect you with a customer care specialist now.";
            case HIGH_RISK_FINANCIAL_ACTION -> "For your safety, this request needs a verified bank specialist. I will transfer you now.";
            case VERIFICATION_FAILED -> "I could not verify the account safely, so I will connect you with a specialist.";
            case FRAUD_OR_DISPUTE -> "I am routing you to the fraud support team now. Please stay on the line.";
            case POLICY_BLOCKED -> "I cannot complete that request in an automated call. I will connect you with a specialist.";
            case LOW_CONFIDENCE -> "I want to make sure this is handled correctly, so I will connect you with a specialist.";
            case SAFETY_HAZARD -> "I am connecting you to a live specialist immediately for your safety.";
        };
    }

    private AgentTurn bankServiceUnavailable(CallSession session) {
        session.requireEscalation(EscalationReason.POLICY_BLOCKED);
        escalateToHuman(session, EscalationReason.POLICY_BLOCKED);
        String message = "The banking service is temporarily unavailable. "
                + "I will connect you with a customer care specialist.";
        session.appendRedactedTranscript("agent", message);
        callSessionPersistence.saveActive(session);
        notifyRealtimeText(session, message);
        return new AgentTurn(
                message,
                CallIntent.HUMAN_ESCALATION,
                true,
                EscalationReason.POLICY_BLOCKED,
                "human_handoff",
                null,
                session.memorySummary()
        );
    }

    private void recordCompletedSession(CallSession session) {
        completedSessions.addFirst(CallSessionSnapshot.completed(session, Instant.now()));
        while (completedSessions.size() > COMPLETED_SESSION_HISTORY_LIMIT) {
            completedSessions.removeLast();
        }
    }

    /**
     * Records the escalation and actually hands the conversation to a person. Used at the points
     * where the customer is being transferred, as opposed to pre-conversation policy blocks during
     * session start where there is nothing yet to hand over.
     */
    private void escalateToHuman(CallSession session, EscalationReason reason) {
        if (operationalMetrics != null) {
            operationalMetrics.recordEscalation(session.getTenantId(), reason);
        }
        if (humanHandoffService == null) {
            return;
        }
        AgentProperties.Handoff config = agentProperties.getHandoff();
        try {
            humanHandoffService.handOff(session, handoffChannel(config.getChannel()), config.getDestination());
        } catch (RuntimeException exception) {
            // Handoff bookkeeping must never break the customer-facing turn.
            log.warn("Human handoff could not be raised for session {}", session.getSessionId(), exception);
        }
    }

    private HandoffChannel handoffChannel(String configured) {
        try {
            return HandoffChannel.valueOf(configured.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (RuntimeException exception) {
            return HandoffChannel.CALLBACK_QUEUE;
        }
    }

    private void recordEscalation(EscalationReason reason) {
        if (operationalMetrics != null) {
            operationalMetrics.recordEscalation(reason);
        }
    }
}
