package com.holos.domain;

import com.holos.auth.AuthenticationMethod;
import com.holos.auth.AuthenticationStatus;
import com.holos.auth.CustomerAuthenticationView;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;
import com.holos.monitoring.LiveToolCall;
import com.holos.monitoring.OperatorState;
import java.util.UUID;

public class CallSession {

    public static final String DEFAULT_TENANT_ID = "platform-demo";

    private final String sessionId;
    private final String tenantId;
    private final String callerPhoneNumber;
    private final Instant startedAt;

    /**
     * "VOICE" (default) or "CHAT" today, set once by {@code BankingVoiceAgentService.startSession}
     * from the caller-supplied channel string and never changed afterward. Not part of the
     * constructor and not carried through {@link #restore}: every existing caller constructs a
     * session without naming a channel, and this stays "VOICE" for all of them, matching every
     * behavior this class already had before a channel concept existed. A restored session (Redis
     * persistence, off by default) loses this back to "VOICE" — an accepted, named gap for now
     * rather than an argument-list change touching the ~30 existing {@code new CallSession(...)}
     * call sites across production and test code for a case that doesn't arise while Redis session
     * persistence stays disabled by default.
     */
    private String channel = "VOICE";

    /** The external {@code AgentDefinition.agentId} this call resolved to, or null when the dialed
     * number was unbound. Same non-constructor, not-restored shape as {@link #channel} and for the
     * same reason: set once by {@code BankingVoiceAgentService.startSession} and read back within
     * the same request by {@code VoiceCallController.twimlFor} to embed as a {@code <Stream>}
     * {@code <Parameter>}, which is what actually carries it to the media WebSocket's own
     * {@code startSession} call once Twilio/Exotel connects -- without that, the resolution done in
     * the initial webhook is silently discarded the moment the media stream reconnects and
     * re-resolves from scratch. */
    private String agentId;

    /** Which {@code AgentVersion.versionId} actually served this call, when {@link #agentId}
     * resolved to a tenant agent with more than one {@code PRODUCTION} version in play (an A/B
     * split — see {@code AgentVersionTrafficRouter}) or just one. Same non-constructor,
     * not-restored shape as {@link #agentId} and {@link #channel}, for the same reason: set once
     * by {@code BankingVoiceAgentService.resolveSystemInstructions} at session start, which is the
     * one place that already decides which version's prompt this call actually runs. Persisted to
     * {@code call_sessions.agent_version_id} so a completed call's outcome can be attributed back
     * to the version that produced it — the gap named in `docs/holos-rebuild-plan.md`'s Stage 4
     * entry on "by agent" QA sampling. */
    private String agentVersionId;

    /** The resolved {@code AgentVersion.llmModel} for whichever version {@link #agentVersionId}
     * names, if that version set one -- {@code null} means "use the platform default"
     * ({@code AgentVoiceConfig.UNSET}'s own meaning). Set alongside {@link #agentVersionId} by
     * {@code BankingVoiceAgentService.resolveSystemInstructions}, the same one place that already
     * resolves the version this call runs. Read by {@code OpenAiRealtimeSessionClient.startSession}
     * to pick which model this call's WebSocket actually connects to -- before this field existed,
     * {@code AgentVersion.llmModel} was captured on every version but nothing in the runtime ever
     * read it back, so every call ran the one platform-wide {@code agent.realtime.openai-model}
     * regardless of what a tenant configured per agent. Not persisted to {@code call_sessions} --
     * unlike {@link #agentVersionId}, there is no compliance/attribution need for this one to
     * survive a process restart; it only needs to exist for the life of the live call. */
    private String llmModel;

    /** True only once the actual consent-disclosure TwiML/ExoML (the {@code <Say>} telling the
     * caller the call may be recorded) has genuinely been returned for this call --
     * {@code VoiceCallController.twimlFor} is the one place that sets this, since reaching that
     * method is what guarantees the disclosure text is in the response. Replaces what {@link
     * com.holos.sessions.CallSessionRecord#apply} used to hardcode to {@code true} unconditionally
     * regardless of whether any disclosure had actually happened -- see that class's own javadoc for
     * why that was a real compliance-data fabrication, not a simplification. */
    private boolean consentDisclosed;

    /** True only once the call actually continued past the disclosure into a connected media
     * stream -- i.e. the caller did not hang up during the {@code <Say>} and audio genuinely began
     * flowing. This is a notice-and-proceed implied-consent model, not an explicit spoken "yes":
     * this codebase has no gather/confirmation step, and claiming one exists would be exactly the
     * same fabrication this field replaces. Set by {@code BankMediaStreamHandler} once the Twilio/
     * Exotel media stream's "start" event is actually processed. */
    private boolean recordingProceeded;

    private String customerId;
    private String authenticationSessionId;
    private AuthenticationStatus authenticationStatus;
    private AuthenticationMethod requiredAuthenticationMethod;
    private String maskedOtpDestination;
    private CustomerVerification verification;
    private CallIntent currentIntent;

    /**
     * The most recent turn's sentiment read — in-memory only, the same "lost on restart, and that
     * is the accepted tradeoff" precedent already established for {@link #pendingFlowNodeId}. Live
     * call monitoring is the sole reader; nothing about authorization or workflow execution may
     * ever depend on it, the same rule {@link SentimentSignal}'s own javadoc already states.
     */
    private SentimentSignal sentiment = SentimentSignal.NEUTRAL;

    private boolean escalationRequired;
    private EscalationReason escalationReason;

    /**
     * Live call monitoring's auto-action trigger: a durable annotation for a supervisor to review
     * later, set by {@code CallFlagPolicyService.evaluate} when a tenant has configured a policy and
     * the call's sentiment has reached it. Deliberately distinct from {@link #escalationRequired} —
     * flagging does not interrupt the call or route it anywhere, and once set it stays set for the
     * rest of the call even if the sentiment read later improves, since the point is a durable
     * record that this call is worth a supervisor's attention, not a live "currently distressed"
     * indicator ({@link #sentiment} already is that).
     */
    private boolean flaggedForReview;
    private CallFlagReason flagReason;
    private int verificationAttempts;
    private String pendingWorkflowInput;

    /**
     * Set when the customer has explicitly confirmed a consequential action this turn. Deliberately
     * in-memory only: a confirmation must be given during the live conversation and must not
     * survive a session reload.
     */
    private boolean pendingActionConfirmed;

    /** Intent awaiting an explicit spoken confirmation, and the input to replay once confirmed. */
    private CallIntent pendingConfirmationIntent;
    private String pendingConfirmationInput;

    /**
     * A lifecycle workflow part-way through collecting what it needs. In-memory only: a half-finished
     * collection is conversation state, and resuming it after a reload would ask the customer to
     * confirm something they no longer remember saying.
     */
    private String pendingWorkflowKey;

    /**
     * Which node of a {@code CONVERSATION_FLOW} agent's graph to resume at, for
     * {@code ConversationFlowRunner}. Same in-memory-only reasoning as {@link #pendingWorkflowKey}:
     * a session reload during a graph-driven call loses this along with everything else pending, and
     * that is the accepted tradeoff already established for the hand-coded path, not a new one.
     *
     * <p>Deliberately not paired with a stored "which agent version" — the caller supplies that
     * explicitly on every turn today, since there is no tenant-level "active production agent"
     * concept yet for a session to remember on its own behalf.
     */
    private String pendingFlowNodeId;

    /**
     * True while a graph-driven run is waiting on an explicit yes/no reply, mirroring
     * {@link #pendingConfirmationIntent} but without forcing a {@code CallIntent} onto a run that
     * was never resolved from one — a graph's node id already says what is pending.
     */
    private boolean awaitingFlowConfirmation;

    private String awaitingSlot;
    private final Map<String, String> workflowSlots = new LinkedHashMap<>();
    private String lastToolName;
    private String lastToolReference;
    private double confidence;
    private OperatorState operatorState = OperatorState.AI;
    private boolean takeoverRequested;
    private String operatorUser;
    private Instant operatorUpdatedAt;
    private final List<LiveToolCall> toolCalls = new ArrayList<>();

    /**
     * Set by the {@code end_call} preset tool. The session itself has no access to the transport
     * (WebSocket session, telephony leg) that would actually terminate the call — only the live
     * handler holding that transport does — so this is a request the handler is expected to poll for
     * and act on after a turn, the same "session records intent, handler owns the transport" split
     * already used for {@link #pendingFlowNodeId} and workflow state.
     */
    private boolean endCallRequested;
    private final List<String> redactedTranscript;
    private final List<String> memoryFacts;

    public CallSession(String sessionId, String callerPhoneNumber) {
        this(sessionId, callerPhoneNumber, DEFAULT_TENANT_ID, Instant.now());
    }

    public CallSession(String sessionId, String callerPhoneNumber, String tenantId) {
        this(sessionId, callerPhoneNumber, tenantId, Instant.now());
    }

    private CallSession(String sessionId, String callerPhoneNumber, String tenantId, Instant startedAt) {
        this.sessionId = Objects.requireNonNull(sessionId);
        this.tenantId = tenantId == null || tenantId.isBlank() ? DEFAULT_TENANT_ID : tenantId;
        this.callerPhoneNumber = callerPhoneNumber == null ? "unknown" : callerPhoneNumber;
        this.startedAt = Objects.requireNonNull(startedAt);
        this.customerId = "cust-" + safeIdentifier(this.callerPhoneNumber, sessionId);
        this.verification = CustomerVerification.ANONYMOUS;
        this.currentIntent = CallIntent.GENERAL_SUPPORT;
        this.redactedTranscript = new ArrayList<>();
        this.memoryFacts = new ArrayList<>();
    }

    public static CallSession restore(
            String sessionId,
            String callerPhoneNumber,
            Instant startedAt,
            String customerId,
            String authenticationSessionId,
            AuthenticationStatus authenticationStatus,
            AuthenticationMethod requiredAuthenticationMethod,
            String maskedOtpDestination,
            CustomerVerification verification,
            CallIntent currentIntent,
            boolean escalationRequired,
            EscalationReason escalationReason,
            int verificationAttempts,
            String pendingWorkflowInput,
            String lastToolName,
            String lastToolReference,
            List<String> redactedTranscript,
            List<String> memoryFacts
    ) {
        return restore(
                sessionId,
                callerPhoneNumber,
                DEFAULT_TENANT_ID,
                startedAt,
                customerId,
                authenticationSessionId,
                authenticationStatus,
                requiredAuthenticationMethod,
                maskedOtpDestination,
                verification,
                currentIntent,
                escalationRequired,
                escalationReason,
                verificationAttempts,
                pendingWorkflowInput,
                lastToolName,
                lastToolReference,
                redactedTranscript,
                memoryFacts
        );
    }

    public static CallSession restore(
            String sessionId,
            String callerPhoneNumber,
            String tenantId,
            Instant startedAt,
            String customerId,
            String authenticationSessionId,
            AuthenticationStatus authenticationStatus,
            AuthenticationMethod requiredAuthenticationMethod,
            String maskedOtpDestination,
            CustomerVerification verification,
            CallIntent currentIntent,
            boolean escalationRequired,
            EscalationReason escalationReason,
            int verificationAttempts,
            String pendingWorkflowInput,
            String lastToolName,
            String lastToolReference,
            List<String> redactedTranscript,
            List<String> memoryFacts
    ) {
        return restore(
                sessionId,
                callerPhoneNumber,
                tenantId,
                startedAt,
                customerId,
                authenticationSessionId,
                authenticationStatus,
                requiredAuthenticationMethod,
                maskedOtpDestination,
                verification,
                currentIntent,
                escalationRequired,
                escalationReason,
                verificationAttempts,
                pendingWorkflowInput,
                lastToolName,
                lastToolReference,
                redactedTranscript,
                memoryFacts,
                0,
                OperatorState.AI,
                false,
                null,
                null,
                List.of()
        );
    }

    public static CallSession restore(
            String sessionId,
            String callerPhoneNumber,
            String tenantId,
            Instant startedAt,
            String customerId,
            String authenticationSessionId,
            AuthenticationStatus authenticationStatus,
            AuthenticationMethod requiredAuthenticationMethod,
            String maskedOtpDestination,
            CustomerVerification verification,
            CallIntent currentIntent,
            boolean escalationRequired,
            EscalationReason escalationReason,
            int verificationAttempts,
            String pendingWorkflowInput,
            String lastToolName,
            String lastToolReference,
            List<String> redactedTranscript,
            List<String> memoryFacts,
            double confidence,
            OperatorState operatorState,
            boolean takeoverRequested,
            String operatorUser,
            Instant operatorUpdatedAt,
            List<LiveToolCall> toolCalls
    ) {
        CallSession session = new CallSession(sessionId, callerPhoneNumber, tenantId, startedAt);
        session.customerId = customerId == null || customerId.isBlank() ? session.customerId : customerId;
        session.authenticationSessionId = authenticationSessionId;
        session.authenticationStatus = authenticationStatus;
        session.requiredAuthenticationMethod = requiredAuthenticationMethod;
        session.maskedOtpDestination = maskedOtpDestination;
        session.verification = verification == null ? CustomerVerification.ANONYMOUS : verification;
        session.currentIntent = currentIntent == null ? CallIntent.GENERAL_SUPPORT : currentIntent;
        session.escalationRequired = escalationRequired;
        session.escalationReason = escalationReason;
        session.verificationAttempts = verificationAttempts;
        session.pendingWorkflowInput = pendingWorkflowInput;
        session.lastToolName = lastToolName;
        session.lastToolReference = lastToolReference;
        session.setConfidence(confidence);
        session.operatorState = operatorState == null ? OperatorState.AI : operatorState;
        session.takeoverRequested = takeoverRequested;
        session.operatorUser = operatorUser;
        session.operatorUpdatedAt = operatorUpdatedAt;
        if (redactedTranscript != null) {
            session.redactedTranscript.addAll(redactedTranscript);
        }
        if (memoryFacts != null) {
            session.memoryFacts.addAll(memoryFacts);
        }
        if (toolCalls != null) {
            session.toolCalls.addAll(toolCalls);
        }
        return session;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getCallerPhoneNumber() {
        return callerPhoneNumber;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel == null || channel.isBlank() ? "VOICE" : channel.toUpperCase(Locale.ROOT);
    }

    public String getAgentId() {
        return agentId;
    }

    public void setAgentId(String agentId) {
        this.agentId = agentId;
    }

    public String getAgentVersionId() {
        return agentVersionId;
    }

    public void setAgentVersionId(String agentVersionId) {
        this.agentVersionId = agentVersionId;
    }

    public String getLlmModel() {
        return llmModel;
    }

    public void setLlmModel(String llmModel) {
        this.llmModel = llmModel;
    }

    public boolean isConsentDisclosed() {
        return consentDisclosed;
    }

    public void markConsentDisclosed() {
        this.consentDisclosed = true;
    }

    public boolean isRecordingProceeded() {
        return recordingProceeded;
    }

    public void markRecordingProceeded() {
        this.recordingProceeded = true;
    }

    /** True for a text-only conversation — no {@link com.holos.realtime.RealtimeSessionClient}
     * transport exists to notify and no voice-infrastructure minutes to bill, so callers use this
     * to skip both rather than exercising a real-time/telephony provider for a session that will
     * never carry audio. */
    public boolean isChatChannel() {
        return "CHAT".equals(channel);
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getAuthenticationSessionId() {
        return authenticationSessionId;
    }

    public AuthenticationStatus getAuthenticationStatus() {
        return authenticationStatus;
    }

    public AuthenticationMethod getRequiredAuthenticationMethod() {
        return requiredAuthenticationMethod;
    }

    public String getMaskedOtpDestination() {
        return maskedOtpDestination;
    }

    public void updateAuthentication(CustomerAuthenticationView authentication) {
        boolean wasVerified = this.authenticationStatus == AuthenticationStatus.VERIFIED;
        this.authenticationSessionId = authentication.authenticationId();
        this.customerId = authentication.customerId();
        this.authenticationStatus = authentication.status();
        this.requiredAuthenticationMethod = authentication.requiredMethod();
        this.maskedOtpDestination = authentication.maskedOtpDestination();
        this.verificationAttempts = authentication.failedAttempts();
        this.verification = switch (authentication.status()) {
            case VERIFIED -> CustomerVerification.VERIFIED;
            case FAILED, ESCALATED, EXPIRED -> CustomerVerification.FAILED;
            case OTP_REQUIRED, OTP_SENT, BIOMETRIC_REQUIRED -> CustomerVerification.PHONE_MATCHED;
        };
        if (!wasVerified && authentication.status() == AuthenticationStatus.VERIFIED) {
            remember("Customer completed step-up authentication");
        }
    }

    public CustomerVerification getVerification() {
        return verification;
    }

    public void setVerification(CustomerVerification verification) {
        this.verification = verification;
    }

    public int getVerificationAttempts() {
        return verificationAttempts;
    }

    public void rememberPendingWorkflowInput(String input) {
        this.pendingWorkflowInput = input;
    }

    public String getPendingWorkflowInput() {
        return pendingWorkflowInput;
    }

    public boolean isPendingActionConfirmed() {
        return pendingActionConfirmed;
    }

    public void awaitConfirmation(CallIntent intent, String replayInput) {
        this.pendingConfirmationIntent = intent;
        this.pendingConfirmationInput = replayInput;
        this.pendingActionConfirmed = false;
    }

    public CallIntent getPendingConfirmationIntent() {
        return pendingConfirmationIntent;
    }

    public String getPendingConfirmationInput() {
        return pendingConfirmationInput;
    }

    public void beginWorkflowRun(String workflowKey) {
        if (!workflowKey.equals(this.pendingWorkflowKey)) {
            // A different workflow means the previous collection is abandoned, not extended.
            this.workflowSlots.clear();
        }
        this.pendingWorkflowKey = workflowKey;
    }

    public String getPendingWorkflowKey() {
        return pendingWorkflowKey;
    }

    public void setPendingFlowNodeId(String nodeId) {
        this.pendingFlowNodeId = nodeId;
    }

    public String getPendingFlowNodeId() {
        return pendingFlowNodeId;
    }

    public void awaitFlowConfirmation() {
        this.awaitingFlowConfirmation = true;
    }

    public boolean isAwaitingFlowConfirmation() {
        return awaitingFlowConfirmation;
    }

    public void clearAwaitingFlowConfirmation() {
        this.awaitingFlowConfirmation = false;
    }

    public void awaitSlot(String slotName) {
        this.awaitingSlot = slotName;
    }

    public String getAwaitingSlot() {
        return awaitingSlot;
    }

    public void captureSlot(String slotName, String value) {
        this.workflowSlots.put(slotName, value);
        this.awaitingSlot = null;
    }

    public Map<String, String> workflowSlots() {
        return Map.copyOf(workflowSlots);
    }

    public void requestEndCall() {
        this.endCallRequested = true;
    }

    public boolean isEndCallRequested() {
        return endCallRequested;
    }

    public void clearWorkflowRun() {
        this.pendingWorkflowKey = null;
        this.pendingFlowNodeId = null;
        this.awaitingFlowConfirmation = false;
        this.awaitingSlot = null;
        this.workflowSlots.clear();
    }

    public void clearPendingConfirmation() {
        this.pendingConfirmationIntent = null;
        this.pendingConfirmationInput = null;
        this.pendingActionConfirmed = false;
    }

    public void confirmPendingAction() {
        this.pendingActionConfirmed = true;
    }

    public void clearPendingActionConfirmation() {
        this.pendingActionConfirmed = false;
    }

    public void clearPendingWorkflowInput() {
        this.pendingWorkflowInput = null;
    }

    public CallIntent getCurrentIntent() {
        return currentIntent;
    }

    public void setCurrentIntent(CallIntent currentIntent) {
        this.currentIntent = currentIntent;
    }

    public double getConfidence() {
        return confidence;
    }

    public void setConfidence(double confidence) {
        this.confidence = Math.max(0, Math.min(1, confidence));
    }

    public OperatorState getOperatorState() {
        return operatorState;
    }

    public boolean isTakeoverRequested() {
        return takeoverRequested;
    }

    public String getOperatorUser() {
        return operatorUser;
    }

    public Instant getOperatorUpdatedAt() {
        return operatorUpdatedAt;
    }

    public List<LiveToolCall> getToolCalls() {
        return List.copyOf(toolCalls);
    }

    /**
     * These four are {@code synchronized}, and each checks the session's current
     * {@link OperatorState} before mutating it — the M2 fix. {@code CallSession} instances live by
     * reference in a shared {@code ConcurrentHashMap<String, CallSession>}
     * ({@code BankingVoiceAgentService}), so without this, two supervisors calling e.g.
     * {@code accept} concurrently raced unguarded on the same fields with silent last-write-wins,
     * and {@code acceptTakeover} would succeed even if no takeover had ever been requested. See the
     * M2 finding in docs/post-pr60-production-readiness-review.md.
     */
    public synchronized void requestTakeover(String operator) {
        requireOperatorState("request a takeover", OperatorState.AI);
        operatorState = OperatorState.TAKEOVER_REQUESTED;
        takeoverRequested = true;
        operatorUser = operator;
        operatorUpdatedAt = Instant.now();
        remember("Operator takeover requested");
    }

    public synchronized void transferToHuman(String operator) {
        requireOperatorState("request a transfer", OperatorState.AI);
        operatorState = OperatorState.TRANSFER_REQUESTED;
        takeoverRequested = true;
        operatorUser = operator;
        operatorUpdatedAt = Instant.now();
        requireEscalation(EscalationReason.CUSTOMER_REQUESTED_AGENT);
        remember("Operator transfer requested");
    }

    public synchronized void acceptTakeover(String operator) {
        requireOperatorState("accept a takeover", OperatorState.TAKEOVER_REQUESTED, OperatorState.TRANSFER_REQUESTED);
        operatorState = OperatorState.HUMAN;
        takeoverRequested = false;
        operatorUser = operator;
        operatorUpdatedAt = Instant.now();
        remember("Human operator took over");
    }

    public synchronized void resumeAi(String operator) {
        requireOperatorState("resume AI control", OperatorState.HUMAN);
        operatorState = OperatorState.AI;
        takeoverRequested = false;
        operatorUser = operator;
        operatorUpdatedAt = Instant.now();
        remember("AI resumed by operator");
    }

    private void requireOperatorState(String action, OperatorState... allowed) {
        for (OperatorState candidate : allowed) {
            if (operatorState == candidate) {
                return;
            }
        }
        throw new CallSessionOperatorStateException(
                "Cannot " + action + " while the session is in state " + operatorState);
    }

    public SentimentSignal getSentiment() {
        return sentiment;
    }

    public void updateSentiment(SentimentSignal sentiment) {
        this.sentiment = sentiment == null ? SentimentSignal.NEUTRAL : sentiment;
    }

    public boolean isEscalationRequired() {
        return escalationRequired;
    }

    public EscalationReason getEscalationReason() {
        return escalationReason;
    }

    public void requireEscalation(EscalationReason reason) {
        this.escalationRequired = true;
        this.escalationReason = reason;
        this.currentIntent = CallIntent.HUMAN_ESCALATION;
        remember("Human handoff required: " + reason.name());
    }

    public boolean isFlaggedForReview() {
        return flaggedForReview;
    }

    public CallFlagReason getFlagReason() {
        return flagReason;
    }

    /** No-op once already flagged, so the first reason recorded is the one that survives. */
    public void flagForReview(CallFlagReason reason) {
        if (flaggedForReview) {
            return;
        }
        this.flaggedForReview = true;
        this.flagReason = reason;
        remember("Flagged for review: " + reason.name());
    }

    public List<String> getRedactedTranscript() {
        return List.copyOf(redactedTranscript);
    }

    public void appendRedactedTranscript(String speaker, String text) {
        redactedTranscript.add(speaker + ": " + text);
    }

    public List<String> getMemoryFacts() {
        return List.copyOf(memoryFacts);
    }

    public void remember(String fact) {
        if (fact != null && !fact.isBlank()) {
            memoryFacts.add(fact);
        }
    }

    public String memorySummary() {
        StringJoiner joiner = new StringJoiner("; ");
        memoryFacts.stream()
                .skip(Math.max(0, memoryFacts.size() - 6))
                .forEach(joiner::add);
        String summary = joiner.toString();
        return summary.isBlank() ? "No prior customer memory for this call." : summary;
    }

    public String getLastToolName() {
        return lastToolName;
    }

    public String getLastToolReference() {
        return lastToolReference;
    }

    public void recordToolResult(String toolName, String toolReference) {
        this.lastToolName = toolName;
        this.lastToolReference = toolReference;
        Instant now = Instant.now();
        this.toolCalls.add(new LiveToolCall(
                "tool_" + UUID.randomUUID(), toolName, toolReference, "COMPLETED", now, now));
        remember("Tool executed: " + toolName + " reference=" + toolReference);
    }

    private String safeIdentifier(String callerPhoneNumber, String sessionId) {
        String digits = callerPhoneNumber == null ? "" : callerPhoneNumber.replaceAll("\\D", "");
        if (!digits.isBlank()) {
            return digits.length() <= 10 ? digits : digits.substring(digits.length() - 10);
        }
        return sessionId.replaceAll("[^A-Za-z0-9-]", "");
    }
}
