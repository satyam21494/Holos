package com.holos.agent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.domain.CallSession;
import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import com.holos.industry.IndustryType;
import com.holos.service.ToolCallResult;
import com.holos.service.WorkflowToolRouter;
import com.holos.tools.ToolAuthorizationDecision;
import com.holos.tools.ToolAuthorizationService;
import com.holos.tools.ToolRegistry;
import com.holos.tools.custom.CustomToolDefinition;
import com.holos.tools.custom.CustomToolDefinitionService;
import com.holos.tools.custom.CustomToolExecutionService;
import com.holos.workflow.WorkflowPhase;
import com.holos.workflow.WorkflowStatus;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FlowGraphToolNodeExecutorTest {

    private static final String TENANT = "acme-bank";
    private static final String TOOL = "lookup_order";

    private ToolAuthorizationService authorization;
    private ToolRegistry registry;
    private CustomToolDefinitionService definitions;
    private CustomToolExecutionService execution;
    private WorkflowToolRouter workflowRouter;
    private EventPublisher events;
    private FlowGraphToolNodeExecutor executor;
    private FlowGraph graph;
    private CallSession session;

    @BeforeEach
    void setUp() {
        authorization = mock(ToolAuthorizationService.class);
        registry = mock(ToolRegistry.class);
        definitions = mock(CustomToolDefinitionService.class);
        execution = mock(CustomToolExecutionService.class);
        workflowRouter = mock(WorkflowToolRouter.class);
        events = mock(EventPublisher.class);
        executor = new FlowGraphToolNodeExecutor(
                authorization, registry, definitions, execution, workflowRouter, events);
        graph = new FlowGraph(
                List.of(new FlowNode("lookup", WorkflowPhase.ACTION, null, TOOL)),
                List.of());
        session = new CallSession("call-1", "+15551234567", TENANT);
    }

    @Test
    void aCustomToolNodeRunsAfterAuthorizationAndEmitsLifecycleAuditEvents() {
        CustomToolDefinition definition = mock(CustomToolDefinition.class);
        when(definitions.findEnabled(TENANT, TOOL)).thenReturn(Optional.of(definition));
        when(authorization.authorize(eq(TOOL), eq(session), eq(IndustryType.FINANCIAL_SERVICES), eq(false)))
                .thenReturn(ToolAuthorizationDecision.allow());
        when(execution.execute(eq(session), eq(IndustryType.FINANCIAL_SERVICES), eq(TOOL), any()))
                .thenReturn(new ToolCallResult(TOOL, true, true, "ref-1", "Done.", Map.of("attempts", 1)));

        FlowExecutionResult result = executor.run(
                graph, "lookup", session, IndustryType.FINANCIAL_SERVICES, "check my order");

        assertThat(result.flowComplete()).isTrue();
        assertThat(result.workflowResult().status()).isEqualTo(WorkflowStatus.COMPLETED);
        assertThat(session.getLastToolName()).isEqualTo(TOOL);
        verify(execution).execute(eq(session), eq(IndustryType.FINANCIAL_SERVICES), eq(TOOL), any());
        verify(events, org.mockito.Mockito.atLeastOnce()).publish(any(DomainEvent.class));
    }

    @Test
    void confirmationStopsBeforeExecutionAndKeepsTheGraphOnTheSameNode() {
        CustomToolDefinition definition = mock(CustomToolDefinition.class);
        when(definition.getDescription()).thenReturn("Look up an order.");
        when(definitions.findEnabled(TENANT, TOOL)).thenReturn(Optional.of(definition));
        when(authorization.authorize(eq(TOOL), eq(session), eq(IndustryType.FINANCIAL_SERVICES), eq(false)))
                .thenReturn(ToolAuthorizationDecision.allowAfterConfirmation());

        FlowExecutionResult result = executor.run(
                graph, "lookup", session, IndustryType.FINANCIAL_SERVICES, "check my order");

        assertThat(result.flowComplete()).isFalse();
        assertThat(result.nextNodeId()).isEqualTo("lookup");
        assertThat(result.workflowResult().status()).isEqualTo(WorkflowStatus.NEEDS_CONFIRMATION);
        verify(execution, never()).execute(any(), any(), any(), any());
    }

    @Test
    void aFailedToolIsHandedOffAndEmitsFailureAudit() {
        CustomToolDefinition definition = mock(CustomToolDefinition.class);
        when(definitions.findEnabled(TENANT, TOOL)).thenReturn(Optional.of(definition));
        when(authorization.authorize(eq(TOOL), eq(session), eq(IndustryType.FINANCIAL_SERVICES), eq(false)))
                .thenReturn(ToolAuthorizationDecision.allow());
        when(execution.execute(eq(session), eq(IndustryType.FINANCIAL_SERVICES), eq(TOOL), any()))
                .thenReturn(new ToolCallResult(TOOL, true, false, null, "failed", Map.of("attempts", 3)));

        FlowExecutionResult result = executor.run(
                graph, "lookup", session, IndustryType.FINANCIAL_SERVICES, "check my order");

        assertThat(result.flowComplete()).isTrue();
        assertThat(result.workflowResult().status()).isEqualTo(WorkflowStatus.HANDED_OFF);
        verify(events, org.mockito.Mockito.atLeastOnce()).publish(any(DomainEvent.class));
    }

    /**
     * The M4 regression test: before the fix, {@code successorOf} ignored {@link FlowEdge#when()}
     * entirely and always took whichever outgoing edge appeared first — here that would have been
     * the {@code REJECTED}-conditioned edge to {@code "escalate"}, since it's declared first, even
     * though the tool actually completed. A tool node built with conditional branching (which
     * {@link FlowGraphValidator} explicitly allows — one edge per {@code WorkflowStatus} plus an
     * unconditional fallback) must route on the tool's real result status, the same way
     * {@link FlowGraphInterpreter} already does for workflow nodes.
     */
    @Test
    void aCompletedToolFollowsTheEdgeConditionedOnCompletedNotWhicheverEdgeCameFirst() {
        FlowGraph branchingGraph = new FlowGraph(
                List.of(
                        new FlowNode("lookup", WorkflowPhase.ACTION, null, TOOL),
                        new FlowNode("escalate", WorkflowPhase.HANDOFF, "escalation_review", null),
                        new FlowNode("notify", WorkflowPhase.RESULT, "notify_customer", null)),
                List.of(
                        new FlowEdge("lookup", "escalate", WorkflowStatus.REJECTED),
                        new FlowEdge("lookup", "notify", WorkflowStatus.COMPLETED)));
        CustomToolDefinition definition = mock(CustomToolDefinition.class);
        when(definitions.findEnabled(TENANT, TOOL)).thenReturn(Optional.of(definition));
        when(authorization.authorize(eq(TOOL), eq(session), eq(IndustryType.FINANCIAL_SERVICES), eq(false)))
                .thenReturn(ToolAuthorizationDecision.allow());
        when(execution.execute(eq(session), eq(IndustryType.FINANCIAL_SERVICES), eq(TOOL), any()))
                .thenReturn(new ToolCallResult(TOOL, true, true, "ref-1", "Done.", Map.of("attempts", 1)));

        FlowExecutionResult result = executor.run(
                branchingGraph, "lookup", session, IndustryType.FINANCIAL_SERVICES, "check my order");

        assertThat(result.flowComplete()).isFalse();
        assertThat(result.nextNodeId()).isEqualTo("notify");
    }

    @Test
    void aDeniedToolFollowsTheEdgeConditionedOnRejectedWhenOneExists() {
        FlowGraph branchingGraph = new FlowGraph(
                List.of(
                        new FlowNode("lookup", WorkflowPhase.ACTION, null, TOOL),
                        new FlowNode("callback", WorkflowPhase.HANDOFF, "offer_callback", null)),
                List.of(new FlowEdge("lookup", "callback", WorkflowStatus.REJECTED)));
        when(authorization.authorize(eq(TOOL), eq(session), eq(IndustryType.FINANCIAL_SERVICES), eq(false)))
                .thenReturn(ToolAuthorizationDecision.deny("not allowed"));

        FlowExecutionResult result = executor.run(
                branchingGraph, "lookup", session, IndustryType.FINANCIAL_SERVICES, "check my order");

        assertThat(result.flowComplete()).isFalse();
        assertThat(result.workflowResult().status()).isEqualTo(WorkflowStatus.REJECTED);
        assertThat(result.nextNodeId()).isEqualTo("callback");
    }
}
