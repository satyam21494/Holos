package com.holos.agent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import com.holos.workflow.LifecycleWorkflowRegistry;
import com.holos.workflow.WorkflowPhase;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * The versioned node contract: every supported field survives a JSON round trip, an unsupported one
 * is refused instead of silently dropped, and a contract version the server does not run is not saved.
 */
@SpringBootTest
class FlowNodeContractTest {

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private FlowGraphValidator validator;

    @Autowired
    private LifecycleWorkflowRegistry registry;

    @Test
    void everySupportedNodeFieldSurvivesAJsonRoundTrip() throws Exception {
        FlowNode node = new FlowNode(
                "submit", WorkflowPhase.INTAKE, "meter_reading_submission", null, 12.5, 40.0,
                "Take the reading", "All done, thanks.", "That reading looks wrong, let's retry.");
        FlowGraph graph = new FlowGraph(List.of(node), List.of());

        FlowGraph copy = objectMapper.readValue(objectMapper.writeValueAsString(graph), FlowGraph.class);

        assertThat(copy).isEqualTo(graph);
        assertThat(copy.nodes().get(0).label()).isEqualTo("Take the reading");
        assertThat(copy.nodes().get(0).successMessage()).isEqualTo("All done, thanks.");
        assertThat(copy.nodes().get(0).failureMessage()).isEqualTo("That reading looks wrong, let's retry.");
        assertThat(copy.contractVersion()).isEqualTo(FlowGraph.CURRENT_CONTRACT_VERSION);
    }

    @Test
    void aGraphStoredBeforeSettingsOrVersionsExistedStillLoadsAndKeepsItsBehaviour() throws Exception {
        String legacy = """
                {"nodes":[{"id":"a","phase":"INTAKE","workflowKey":"meter_reading_submission","x":1.0,"y":2.0}],
                 "edges":[]}
                """;

        FlowGraph graph = objectMapper.readValue(legacy, FlowGraph.class);

        assertThat(graph.contractVersion()).isEqualTo(1);
        assertThat(graph.nodes().get(0).label()).isNull();
        assertThat(graph.nodes().get(0).successMessage()).isNull();
        validator.validate(graph);
    }

    @Test
    void anUnsupportedNodeSettingIsRefusedRatherThanSilentlyDropped() {
        String withExpression = """
                {"nodes":[{"id":"a","phase":"INTAKE","workflowKey":"meter_reading_submission",
                           "expression":"context.intent == 'support'"}],"edges":[]}
                """;

        assertThatThrownBy(() -> objectMapper.readValue(withExpression, FlowGraph.class))
                .isInstanceOf(UnrecognizedPropertyException.class)
                .hasMessageContaining("expression");
    }

    @Test
    void anUnsupportedEdgeFieldIsRefusedToo() {
        String edge = """
                {"nodes":[],"edges":[{"from":"a","to":"b","priority":3}]}
                """;

        assertThatThrownBy(() -> objectMapper.readValue(edge, FlowGraph.class))
                .isInstanceOf(UnrecognizedPropertyException.class)
                .hasMessageContaining("priority");
    }

    @Test
    void overLongTextIsRejectedNotTruncated() {
        String tooLong = "x".repeat(FlowNode.LABEL_MAX + 1);
        assertThatThrownBy(() -> new FlowNode("a", WorkflowPhase.INTAKE, "meter_reading_submission", null, null, null,
                tooLong, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("label")
                .hasMessageContaining(String.valueOf(FlowNode.LABEL_MAX));

        String longMessage = "y".repeat(FlowNode.MESSAGE_MAX + 1);
        assertThatThrownBy(() -> new FlowNode("a", WorkflowPhase.INTAKE, "meter_reading_submission", null, null, null,
                null, longMessage, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("successMessage");
    }

    @Test
    void blankSettingsAreTreatedAsNotSet() {
        FlowNode node = new FlowNode("a", WorkflowPhase.INTAKE, "meter_reading_submission", null, null, null,
                "   ", "", " ");

        assertThat(node.label()).isNull();
        assertThat(node.successMessage()).isNull();
        assertThat(node.failureMessage()).isNull();
        assertThat(node.displayName()).isEqualTo("meter_reading_submission");
    }

    @Test
    void aContractVersionTheServerDoesNotRunIsNotSaved() {
        FlowGraph future = new FlowGraph(
                List.of(new FlowNode("a", WorkflowPhase.INTAKE, "meter_reading_submission")), List.of(), 2);

        assertThatThrownBy(() -> validator.validate(future))
                .isInstanceOf(FlowGraphValidationException.class)
                .hasMessageContaining("Unsupported flow contract version 2");
    }

    @Test
    void theRegistryStillKnowsTheWorkflowTheseTestsRelyOn() {
        assertThat(registry.find("meter_reading_submission")).isPresent();
    }
}
