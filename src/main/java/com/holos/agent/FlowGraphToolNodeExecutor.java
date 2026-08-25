package com.holos.agent;

import com.holos.domain.CallIntent;
import com.holos.domain.CallSession;
import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import com.holos.industry.IndustryType;
import com.holos.service.ToolCallResult;
import com.holos.service.WorkflowToolRouter;
import com.holos.tools.ToolAuthorizationDecision;
import com.holos.tools.ToolAuthorizationService;
import com.holos.tools.ToolRegistry;
import com.holos.tools.custom.CustomToolDefinitionService;
import com.holos.tools.custom.CustomToolExecutionService;
import com.holos.workflow.WorkflowPhase;
import com.holos.workflow.WorkflowResult;
import com.holos.workflow.WorkflowStatus;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * Executes the tool kind of graph node. This deliberately sits beside
 * {@link FlowGraphInterpreter}: workflow nodes keep their existing phase executor while tool
 * nodes use the same authorization boundary as model-proposed tools and the existing custom
 * webhook executor.
 */
@Service
public class FlowGraphToolNodeExecutor {

    private final ToolAuthorizationService toolAuthorizationService;
    private final ToolRegistry toolRegistry;
    private final CustomToolDefinitionService customToolDefinitionService;
    private final CustomToolExecutionService customToolExecutionService;
    private final WorkflowToolRouter workflowToolRouter;
    private final EventPublisher eventPublisher;

    public FlowGraphToolNodeExecutor(
            ToolAuthorizationService toolAuthorizationService,
            ToolRegistry toolRegistry,
            CustomToolDefinitionService customToolDefinitionService,
            CustomToolExecutionService customToolExecutionService,
            WorkflowToolRouter workflowToolRouter,
            EventPublisher eventPublisher
    ) {
        this.toolAuthorizationService = toolAuthorizationService;
        this.toolRegistry = toolRegistry;
        this.customToolDefinitionService = customToolDefinitionService;
        this.customToolExecutionService = customToolExecutionService;
        this.workflowToolRouter = workflowToolRouter;
        this.eventPublisher = eventPublisher;
    }

    public FlowExecutionResult run(
            FlowGraph graph,
            String currentNodeId,
            CallSession session,
            IndustryType industry,
            String redactedUtterance
    ) {
        Map<String, FlowNode> nodesById = graph.nodes().stream()
                .collect(Collectors.toMap(FlowNode::id, node -> node));
        String nodeId = currentNodeId == null || currentNodeId.isBlank()
                ? resolveRoot(graph)
                : currentNodeId;
        FlowNode node = nodesById.get(nodeId);
        if (node == null) {
            throw new IllegalArgumentException("Node '" + nodeId + "' does not exist in this graph.");
        }
        if (!node.isToolNode()) {
            throw new IllegalArgumentException("Node '" + nodeId + "' is not a tool node.");
        }

        WorkflowResult result = execute(node, session, industry, redactedUtterance);
        String explicitTarget = edgeFor(graph, nodeId, result.status());

        // Mirrors FlowGraphInterpreter.run's own per-status resolution exactly — a tool node fans
        // out on the same rules a workflow node does (FlowGraphValidator validates both the same
        // way: one edge per WorkflowStatus plus an unconditional fallback). Before this fix,
        // successorOf ignored FlowEdge.when() entirely and always took the first outgoing edge
        // regardless of the tool's actual result status, so any tool node built with conditional
        // branching routed nondeterministically. See the M4 finding in
        // docs/post-pr60-production-readiness-review.md.
        return switch (result.status()) {
            // COMPLETED is the only status an unconditional edge applies to — same rule as
            // FlowGraphInterpreter, so a tool node authored before conditions existed keeps working.
            case COMPLETED -> {
                String target = explicitTarget != null ? explicitTarget : unconditionalEdgeFrom(graph, nodeId);
                yield target == null
                        ? new FlowExecutionResult(result, null, true)
                        : new FlowExecutionResult(result, target, false);
            }
            // Routes only on an edge that explicitly names HANDED_OFF; a plain edge never catches it.
            case HANDED_OFF -> explicitTarget == null
                    ? new FlowExecutionResult(result, null, true)
                    : new FlowExecutionResult(result, explicitTarget, false);
            // Routes only on an edge that explicitly names REJECTED; otherwise stays at this node so
            // the caller can retry rather than being silently redirected.
            case REJECTED -> explicitTarget == null
                    ? new FlowExecutionResult(result, nodeId, false)
                    : new FlowExecutionResult(result, explicitTarget, false);
            // Mid-turn states of the same node — routing away would abandon work the node has not
            // finished, so these ignore edges entirely, same as FlowGraphInterpreter.
            case NEEDS_INPUT, NEEDS_VERIFICATION, NEEDS_CONFIRMATION ->
                    new FlowExecutionResult(result, nodeId, false);
        };
    }

    private WorkflowResult execute(
            FlowNode node, CallSession session, IndustryType industry, String redactedUtterance
    ) {
        String toolName = node.toolName();
        publish("TOOL_PROPOSED", session, node, Map.of("decision", "pending"));

        ToolAuthorizationDecision decision = toolAuthorizationService.authorize(
                toolName, session, industry, session.isPendingActionConfirmed());
        if (!decision.allowed()) {
            publish("TOOL_DENIED", session, node, Map.of("reason", safe(decision.denialReason())));
            return WorkflowResult.rejected(decision.denialReason());
        }
        if (decision.confirmationRequired()) {
            String prompt = customToolDefinitionService.findEnabled(session.getTenantId(), toolName)
                    .map(definition -> "Just to confirm: should I go ahead with " + definition.getDescription() + "?")
                    .orElse("Just to confirm: should I go ahead with this action?");
            publish("TOOL_PROPOSED", session, node, Map.of("decision", "confirmation_required"));
            return WorkflowResult.needsConfirmation(prompt);
        }

        publish("TOOL_APPROVED", session, node, Map.of());
        publish("TOOL_STARTED", session, node, Map.of());
        ToolCallResult result = invoke(toolName, session, industry, redactedUtterance);
        if (!result.executed()) {
            publish("TOOL_DENIED", session, node, Map.of("reason", safe(result.userMessage())));
            return WorkflowResult.rejected(result.userMessage());
        }

        if (result.success()) {
            session.recordToolResult(toolName, result.referenceId());
            publish("TOOL_COMPLETED", session, node, auditPayload(result));
            return WorkflowResult.completed(result.userMessage(), result.referenceId(), stringPayload(result));
        }

        publish("TOOL_FAILED", session, node, auditPayload(result));
        return WorkflowResult.handedOff(
                "I could not complete that action. I will connect you with a specialist.",
                WorkflowPhase.HANDOFF
        );
    }

    private ToolCallResult invoke(
            String toolName, CallSession session, IndustryType industry, String redactedUtterance
    ) {
        if (customToolDefinitionService.findEnabled(session.getTenantId(), toolName).isPresent()) {
            return customToolExecutionService.execute(
                    session, industry, toolName, toolParameters(session, redactedUtterance));
        }

        CallIntent intent = switch (toolName) {
            case "block_card" -> CallIntent.CARD_BLOCK;
            case "balance_inquiry" -> CallIntent.BALANCE_INQUIRY;
            case "loan_emi_inquiry" -> CallIntent.LOAN_STATUS;
            case "bill_payment" -> CallIntent.BILL_PAYMENT;
            default -> null;
        };
        if (intent == null || toolRegistry.find(toolName).isEmpty()) {
            return ToolCallResult.notExecuted("Tool " + toolName + " is not executable from a graph node.");
        }
        return workflowToolRouter.route(session, intent, redactedUtterance);
    }

    private Map<String, Object> toolParameters(CallSession session, String redactedUtterance) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.putAll(session.workflowSlots());
        params.put("customerId", session.getCustomerId());
        params.put("sessionId", session.getSessionId());
        if (redactedUtterance != null && !redactedUtterance.isBlank()) {
            params.put("utterance", redactedUtterance);
        }
        return Map.copyOf(params);
    }

    private Map<String, String> stringPayload(ToolCallResult result) {
        return result.safePayload().entrySet().stream()
                .filter(entry -> entry.getValue() != null)
                .collect(Collectors.toUnmodifiableMap(
                        Map.Entry::getKey,
                        entry -> safe(String.valueOf(entry.getValue()))
                ));
    }

    private Map<String, String> auditPayload(ToolCallResult result) {
        Map<String, String> payload = new LinkedHashMap<>();
        payload.put("success", Boolean.toString(result.success()));
        if (result.referenceId() != null) {
            payload.put("reference", result.referenceId());
        }
        for (String key : Set.of("statusCode", "attempts", "maxAttempts", "error")) {
            Object value = result.safePayload().get(key);
            if (value != null) {
                payload.put(key, safe(String.valueOf(value)));
            }
        }
        return Map.copyOf(payload);
    }

    private void publish(String type, CallSession session, FlowNode node, Map<String, String> extra) {
        Map<String, String> payload = new LinkedHashMap<>();
        payload.put("nodeId", node.id());
        payload.put("toolName", node.toolName());
        payload.put("sessionId", session.getSessionId());
        payload.putAll(extra);
        eventPublisher.publish(DomainEvent.forTenant(
                type,
                session.getSessionId() + ":" + node.id(),
                session.getTenantId(),
                payload
        ));
    }

    /** The edge out of {@code nodeId} that explicitly names {@code status}, if the author drew one.
     * {@link FlowGraphValidator} guarantees at most one per (node, status), so this never picks
     * arbitrarily from several — mirrors {@code FlowGraphInterpreter.edgeFor} exactly. */
    private String edgeFor(FlowGraph graph, String nodeId, WorkflowStatus status) {
        return graph.edges().stream()
                .filter(edge -> edge.from().equals(nodeId) && edge.when() == status)
                .map(FlowEdge::to)
                .findFirst()
                .orElse(null);
    }

    private String unconditionalEdgeFrom(FlowGraph graph, String nodeId) {
        return graph.edges().stream()
                .filter(edge -> edge.from().equals(nodeId) && edge.when() == null)
                .map(FlowEdge::to)
                .findFirst()
                .orElse(null);
    }

    private String resolveRoot(FlowGraph graph) {
        Set<String> hasIncoming = graph.edges().stream().map(FlowEdge::to).collect(Collectors.toSet());
        return graph.nodes().stream()
                .map(FlowNode::id)
                .filter(id -> !hasIncoming.contains(id))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Graph has no root node."));
    }

    private String safe(String value) {
        return value == null ? "" : value.length() > 500 ? value.substring(0, 500) : value;
    }
}
