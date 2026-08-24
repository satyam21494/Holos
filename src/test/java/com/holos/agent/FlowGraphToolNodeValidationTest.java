package com.holos.agent;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.holos.industry.utilities.MockUtilityAccountClient;
import com.holos.industry.utilities.UtilityAccountClient;
import com.holos.industry.utilities.workflow.BillEnquiryWorkflow;
import com.holos.industry.utilities.workflow.MeterReadingSubmissionWorkflow;
import com.holos.industry.utilities.workflow.OutageReportWorkflow;
import com.holos.tenant.policy.TenantPolicyProperties;
import com.holos.tenant.policy.TenantPolicyProvider;
import com.holos.tools.ToolRegistry;
import com.holos.workflow.LifecycleWorkflowRegistry;
import com.holos.workflow.WorkflowPhase;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FlowGraphToolNodeValidationTest {

    private FlowGraphValidator validator;

    @BeforeEach
    void setUp() {
        UtilityAccountClient client = new MockUtilityAccountClient();
        TenantPolicyProvider policies = new TenantPolicyProvider(new TenantPolicyProperties());
        LifecycleWorkflowRegistry workflows = new LifecycleWorkflowRegistry(List.of(
                new MeterReadingSubmissionWorkflow(client, policies),
                new BillEnquiryWorkflow(client, policies),
                new OutageReportWorkflow(client)));
        invokeWorkflowIndex(workflows);
        ToolRegistry tools = new ToolRegistry();
        invokeBuiltInRegistration(tools);
        validator = new FlowGraphValidator(workflows, tools, null);
    }

    @Test
    void aBuiltInFunctionCanBeAuthoredAsAGraphNode() {
        FlowGraph graph = new FlowGraph(
                List.of(new FlowNode("balance", WorkflowPhase.LOOKUP, null, "balance_inquiry")),
                List.of());

        assertThatCode(() -> validator.validate(graph, "acme-bank")).doesNotThrowAnyException();
    }

    @Test
    void anUnknownToolCannotBeAuthoredIntoATenantGraph() {
        FlowGraph graph = new FlowGraph(
                List.of(new FlowNode("unknown", WorkflowPhase.ACTION, null, "not_registered")),
                List.of());

        assertThatThrownBy(() -> validator.validate(graph, "acme-bank"))
                .isInstanceOf(FlowGraphValidationException.class)
                .hasMessageContaining("not_registered")
                .hasMessageContaining("acme-bank");
    }

    private void invokeBuiltInRegistration(ToolRegistry tools) {
        try {
            var method = ToolRegistry.class.getDeclaredMethod("registerBuiltInTools");
            method.setAccessible(true);
            method.invoke(tools);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to initialise the test tool registry.", exception);
        }
    }

    private void invokeWorkflowIndex(LifecycleWorkflowRegistry workflows) {
        try {
            var method = LifecycleWorkflowRegistry.class.getDeclaredMethod("index");
            method.setAccessible(true);
            method.invoke(workflows);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to initialise the test workflow registry.", exception);
        }
    }
}
