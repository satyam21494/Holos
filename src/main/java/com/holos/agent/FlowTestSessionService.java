package com.holos.agent;

import com.holos.domain.CallSession;
import com.holos.domain.CustomerVerification;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * Lets a builder run turns through a {@code CONVERSATION_FLOW} version — DRAFT included — directly
 * from the graph editor, without a phone number, a carrier, or any real call. The one thing that
 * matters most about this class is what it deliberately does <em>not</em> touch: it never calls
 * {@code BankingVoiceAgentService.startSession} or {@code CallSessionPersistence.saveActive}, which
 * is what {@code BankMediaStreamHandler}'s existing {@code flow.utterance} WebSocket event does for
 * a real call. That path persists a {@link CallSession} the tenant's own Call History then reads
 * back (see {@code CallHistoryController}) — routing a test through it would put every trial run a
 * builder makes on a draft agent into the same list as their customers' real calls, with no way to
 * tell them apart. A test session here lives only in {@link #sessions}, is never billed, never
 * generates an outbox event, and disappears the moment it is ended or the process restarts. The one
 * deliberate exception is {@code AgentDefinition.hasBeenTested}, a single boolean flipped once via
 * {@link AgentVersionService#markTested} — not the conversation itself, just the fact that one
 * happened, which is what the onboarding checklist needs.
 *
 * <p>{@link ConversationFlowRunner#handleUtterance} still requires a real {@link CallSession} — it
 * reads and mutates slot-capture and confirmation state directly on it — so one is constructed
 * per test session with {@code new CallSession(id, "test-caller", tenantId)}, the same
 * constructor a real call uses, just never handed to persistence.
 *
 * <p>No cleanup task exists yet for abandoned sessions; each holds a small amount of slot/transcript
 * state. Acceptable for a first cut of a builder-only feature — worth a scheduled sweep before this
 * sees meaningful traffic, not before.
 */
@Service
public class FlowTestSessionService {

    private final AgentVersionService agentVersionService;
    private final ConversationFlowRunner conversationFlowRunner;
    private final Map<String, TestSession> sessions = new ConcurrentHashMap<>();

    public FlowTestSessionService(
            AgentVersionService agentVersionService, ConversationFlowRunner conversationFlowRunner
    ) {
        this.agentVersionService = agentVersionService;
        this.conversationFlowRunner = conversationFlowRunner;
    }

    /**
     * Validates that {@code versionId} both exists for {@code tenantId}/{@code agentId} and is a
     * {@code CONVERSATION_FLOW} — a {@code SINGLE_PROMPT} version has no execution path outside the
     * live realtime-voice pipeline today (see {@code BankingVoiceAgentService.resolveSystemInstructions}'s
     * own javadoc), so testing one here would silently do nothing useful rather than genuinely work.
     * Rejected with {@link IllegalArgumentException} rather than pretended to work.
     */
    public String start(String tenantId, String agentId, String versionId) {
        AgentDefinition agent = agentVersionService.requireAgent(tenantId, agentId);
        AgentVersion version = agentVersionService.requireVersion(agent, versionId);
        if (version.getAgentType() != AgentType.CONVERSATION_FLOW) {
            throw new IllegalArgumentException(
                    "Only a CONVERSATION_FLOW version can be tested here today; " + versionId
                            + " is " + version.getAgentType() + ".");
        }
        // The one thing this deliberately-unpersisted feature leaves behind — see OnboardingService.
        agentVersionService.markTested(agent);

        String testSessionId = "test_" + UUID.randomUUID();
        CallSession callSession = new CallSession(testSessionId, "test-caller", tenantId);
        // A fresh CallSession defaults to ANONYMOUS, and ConversationFlowRunner's own javadoc is
        // explicit that it never starts a step-up authentication challenge for NEEDS_VERIFICATION —
        // that belongs to the OTP subsystem, which a graph-driven turn doesn't go through at all.
        // Left at ANONYMOUS, any identity-gated node in the graph (most real workflows have at least
        // one) would return NEEDS_VERIFICATION on the very first turn and could never progress past
        // it in this surface -- not "testing the flow," just permanently stuck on it. Pre-verifying
        // here is what makes the rest of the graph actually reachable to test.
        callSession.setVerification(CustomerVerification.VERIFIED);
        sessions.put(testSessionId, new TestSession(tenantId, versionId, callSession, Instant.now(), new ArrayList<>()));
        return testSessionId;
    }

    /** @throws EntityNotFoundException if the session is unknown or belongs to another tenant —
     * identical in shape, for the same reason {@code AgentVersionService.requireVersion} treats a
     * cross-tenant id as not found rather than forbidden. */
    public FlowExecutionResult turn(String tenantId, String testSessionId, String text) {
        return turnWithTrace(tenantId, testSessionId, text).result();
    }

    /** One turn plus what it actually ran. The trace is also kept on the session so the editor can
     * reload it; at most {@value #MAX_TRACED_TURNS} turns are retained per session. */
    public TracedTurn turnWithTrace(String tenantId, String testSessionId, String text) {
        TestSession session = requireOwnedSession(tenantId, testSessionId);
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("text must not be blank.");
        }
        session.callSession.appendRedactedTranscript("customer", text);
        long started = System.nanoTime();
        FlowExecutionResult result = conversationFlowRunner.handleUtterance(
                session.callSession, session.agentVersionId, text, text);
        long latencyMs = Math.max(0, Math.round((System.nanoTime() - started) / 1_000_000.0));
        session.callSession.appendRedactedTranscript("agent", result.workflowResult().spokenMessage());

        FlowTurnTrace trace;
        synchronized (session.trace) {
            trace = traceFor(session, result, latencyMs, session.trace.size() + 1);
            if (session.trace.size() >= MAX_TRACED_TURNS) {
                session.trace.remove(0);
            }
            session.trace.add(trace);
        }
        return new TracedTurn(result, trace);
    }

    /** @throws EntityNotFoundException for an unknown or another tenant's session, like {@link #turn}. */
    public FlowTestTraceResponse trace(String tenantId, String testSessionId) {
        TestSession session = requireOwnedSession(tenantId, testSessionId);
        synchronized (session.trace) {
            return FlowTestTraceResponse.of(testSessionId, session.trace);
        }
    }

    private FlowTurnTrace traceFor(TestSession session, FlowExecutionResult result, long latencyMs, int turn) {
        FlowNode node = result.ranNode();
        return new FlowTurnTrace(
                turn,
                result.ranNodeId(),
                node == null ? result.ranNodeId() : node.displayName(),
                node != null && node.isToolNode() ? "tool" : "workflow",
                node != null && node.isToolNode() ? node.toolName() : null,
                result.workflowResult().status().name(),
                result.nextNodeId(),
                result.flowComplete(),
                latencyMs,
                result.messageOverridden(),
                session.callSession.workflowSlots().keySet().stream().sorted().toList()
        );
    }

    public record TracedTurn(FlowExecutionResult result, FlowTurnTrace trace) {
    }

    public void end(String tenantId, String testSessionId) {
        TestSession session = sessions.get(testSessionId);
        if (session != null && session.tenantId.equals(tenantId)) {
            sessions.remove(testSessionId);
        }
        // Ending an unknown or already-ended session is a no-op, not an error -- a client racing a
        // double-click or an unmount-then-cleanup effect should never see a failure for this.
    }

    private TestSession requireOwnedSession(String tenantId, String testSessionId) {
        TestSession session = sessions.get(testSessionId);
        if (session == null || !session.tenantId.equals(tenantId)) {
            throw new EntityNotFoundException("Unknown test session: " + testSessionId);
        }
        return session;
    }

    private static final int MAX_TRACED_TURNS = 200;

    private record TestSession(
            String tenantId, String agentVersionId, CallSession callSession, Instant startedAt, List<FlowTurnTrace> trace
    ) {
    }
}
