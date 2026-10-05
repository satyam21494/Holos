package com.holos.agent;

import com.holos.domain.CallSession;
import com.holos.industry.IndustryType;
import com.holos.service.ConfirmationInterpreter;
import com.holos.workflow.LifecycleWorkflow;
import com.holos.workflow.LifecycleWorkflowRegistry;
import com.holos.workflow.WorkflowContext;
import org.springframework.stereotype.Service;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Drives one real conversational turn of a {@code CONVERSATION_FLOW} agent through
 * {@link FlowGraphInterpreter}, translating between {@link CallSession}'s real, per-call state and
 * the interpreter's stateless {@code (graph, currentNodeId, context) → result} contract — the same
 * relationship {@code LifecycleConversationRouter} already has to {@code WorkflowExecutor} for a
 * single hand-coded workflow, applied one level up.
 *
 * <p><b>Scope, stated plainly rather than left to be discovered by absence.</b> This class handles
 * the two things a graph-driven turn genuinely needs beyond what the interpreter already does:
 * routing a reply into a slot the current node is waiting on, and interpreting a yes/no reply when a
 * node is waiting on confirmation — using {@link ConfirmationInterpreter}'s existing deterministic
 * keyword matching, not a model's reading of consent, for the same reason
 * {@code BankingVoiceAgentService} already insists on it for the hand-coded path.
 *
 * <p>Deliberately <em>not</em> replicated here: safety-hazard short-circuiting, language/sentiment
 * detection, DTMF-driven confirmation, and step-up authentication. Those belong to intent
 * classification and the OTP subsystem, which a graph-driven turn does not go through — a
 * {@code NEEDS_VERIFICATION} result is returned to the caller to speak, but nothing here starts an
 * authentication challenge for it, since building that integration was not part of proving the
 * interpreter can drive a real call.
 */
@Service
public class ConversationFlowRunner {

    private final AgentVersionRepository agentVersionRepository;
    private final AgentVersionService agentVersionService;
    private final FlowGraphInterpreter interpreter;
    private final FlowGraphToolNodeExecutor toolNodeExecutor;
    private final LifecycleWorkflowRegistry workflowRegistry;
    private final ConfirmationInterpreter confirmationInterpreter;

    public ConversationFlowRunner(
            AgentVersionRepository agentVersionRepository,
            AgentVersionService agentVersionService,
            FlowGraphInterpreter interpreter,
            FlowGraphToolNodeExecutor toolNodeExecutor,
            LifecycleWorkflowRegistry workflowRegistry,
            ConfirmationInterpreter confirmationInterpreter
    ) {
        this.agentVersionRepository = agentVersionRepository;
        this.agentVersionService = agentVersionService;
        this.interpreter = interpreter;
        this.toolNodeExecutor = toolNodeExecutor;
        this.workflowRegistry = workflowRegistry;
        this.confirmationInterpreter = confirmationInterpreter;
    }

    /**
     * @param agentVersionId the {@code CONVERSATION_FLOW} version to run — supplied by the caller on
     *                       every turn; see {@link CallSession#getPendingFlowNodeId()}'s javadoc for
     *                       why this is not itself session state yet
     * @param rawUtterance   the caller's words before redaction, needed only when a slot value would
     *                       otherwise be stripped by the redactor (a meter reading, for example) —
     *                       see {@link LifecycleWorkflow#extractSlotValue}
     * @param redactedText   the same utterance, already safe to store — used for everything else,
     *                       including the confirmation reply and the slot-capture fallback
     */
    public FlowExecutionResult handleUtterance(
            CallSession session, String agentVersionId, String rawUtterance, String redactedText
    ) {
        AgentVersion version = resolveConversationFlowVersion(agentVersionId, session.getTenantId());
        FlowGraph graph = agentVersionService.readGraph(version);

        applyIncomingReply(session, graph, redactedText, rawUtterance);

        WorkflowContext context = contextFor(session);
        FlowNode currentNode = currentNode(graph, session.getPendingFlowNodeId());
        FlowExecutionResult result = currentNode.isToolNode()
                ? toolNodeExecutor.run(
                        graph,
                        session.getPendingFlowNodeId(),
                        session,
                        IndustryType.from(version.getAgentDefinition().getIndustry()),
                        redactedText
                )
                : interpreter.run(graph, session.getPendingFlowNodeId(), context);

        result = withAuthoredMessage(currentNode, result);
        applyOutcomeToSession(session, result);
        return result;
    }

    /**
     * Applies the node's authored wording and records which node ran. Only two outcomes are ever
     * reworded: {@code COMPLETED} takes {@code successMessage} and {@code REJECTED} takes
     * {@code failureMessage}. Mid-turn prompts (missing input, verification, confirmation) and a
     * handoff keep the step's own words, because replacing them could hide the very thing the caller
     * must respond to. Routing already happened on the unchanged status, so wording never moves a call.
     */
    private FlowExecutionResult withAuthoredMessage(FlowNode node, FlowExecutionResult result) {
        String authored = switch (result.workflowResult().status()) {
            case COMPLETED -> node.successMessage();
            case REJECTED -> node.failureMessage();
            default -> null;
        };
        if (authored == null) {
            return result.annotated(node, result.workflowResult(), false);
        }
        return result.annotated(node, result.workflowResult().withSpokenMessage(authored), true);
    }

    private void applyIncomingReply(CallSession session, FlowGraph graph, String redactedText, String rawUtterance) {
        if (session.getAwaitingSlot() != null) {
            String slotName = session.getAwaitingSlot();
            String value = currentWorkflow(session, graph)
                    .flatMap(workflow -> workflow.extractSlotValue(slotName, rawUtterance, session.getTenantId()))
                    .orElse(redactedText);
            session.captureSlot(slotName, value);
            return;
        }

        if (session.isAwaitingFlowConfirmation()) {
            session.clearAwaitingFlowConfirmation();
            ConfirmationInterpreter.Reply reply = confirmationInterpreter.interpret(redactedText);
            if (reply == ConfirmationInterpreter.Reply.AFFIRMATIVE) {
                session.confirmPendingAction();
            } else {
                session.clearPendingActionConfirmation();
            }
            // NEGATIVE and UNCLEAR both leave customerConfirmed false: the node re-runs, its own
            // requiresConfirmation()/confirmationPrompt() asks again, exactly as a hand-coded
            // workflow's own confirmation gate already behaves when nothing affirmative was heard.
        }
    }

    private void applyOutcomeToSession(CallSession session, FlowExecutionResult result) {
        if (result.flowComplete()) {
            session.clearWorkflowRun();
            return;
        }

        session.setPendingFlowNodeId(result.nextNodeId());
        switch (result.workflowResult().status()) {
            case NEEDS_INPUT -> session.awaitSlot(result.workflowResult().missingSlots().get(0));
            case NEEDS_CONFIRMATION -> session.awaitFlowConfirmation();
            default -> {
                // NEEDS_VERIFICATION and REJECTED both simply stay parked on the same node — see the
                // class javadoc for why NEEDS_VERIFICATION does not additionally start a challenge.
            }
        }
    }

    private java.util.Optional<LifecycleWorkflow> currentWorkflow(CallSession session, FlowGraph graph) {
        String nodeId = session.getPendingFlowNodeId();
        if (nodeId == null) {
            return java.util.Optional.empty();
        }
        return graph.nodes().stream()
                .filter(node -> node.id().equals(nodeId))
                .filter(node -> !node.isToolNode())
                .findFirst()
                .flatMap(node -> workflowRegistry.find(node.workflowKey()));
    }

    private FlowNode currentNode(FlowGraph graph, String pendingNodeId) {
        String nodeId = pendingNodeId;
        if (nodeId == null || nodeId.isBlank()) {
            Set<String> incoming = graph.edges().stream().map(FlowEdge::to).collect(Collectors.toSet());
            nodeId = graph.nodes().stream()
                    .map(FlowNode::id)
                    .filter(id -> !incoming.contains(id))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("Graph has no root node."));
        }
        String resolvedNodeId = nodeId;
        return graph.nodes().stream()
                .filter(node -> node.id().equals(resolvedNodeId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Graph node not found: " + resolvedNodeId));
    }

    /**
     * {@code agentVersionRepository.findByVersionId} is a plain global lookup with no tenant
     * predicate of its own — fine when the only caller was test code, not fine once a real session
     * can name an arbitrary {@code agentVersionId} (see {@code FlowTestSessionService}, the first
     * caller that lets a tenant-scoped actor choose this value at all). Checked here, once, rather
     * than pushed onto every caller: a version belonging to another tenant is reported identically
     * to one that doesn't exist, so this never confirms or denies another tenant's version ids.
     */
    private AgentVersion resolveConversationFlowVersion(String agentVersionId, String tenantId) {
        AgentVersion version = agentVersionRepository.findByVersionId(agentVersionId)
                .filter(candidate -> candidate.getAgentDefinition().getTenantId().equals(tenantId))
                .orElseThrow(() -> new IllegalArgumentException("Unknown agent version: " + agentVersionId));
        if (version.getAgentType() != AgentType.CONVERSATION_FLOW) {
            throw new IllegalArgumentException(
                    "Agent version " + agentVersionId + " is " + version.getAgentType()
                            + ", not a conversation flow.");
        }
        return version;
    }

    private WorkflowContext contextFor(CallSession session) {
        return new WorkflowContext(
                session.getTenantId(),
                session.getSessionId(),
                session.getCustomerId(),
                session.getVerification(),
                session.isPendingActionConfirmed(),
                session.workflowSlots()
        );
    }
}
