package com.holos.agent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.domain.CustomerVerification;
import com.holos.workflow.*;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class ExampleClaimWorkflowsTest {
    @Autowired ObjectMapper mapper;
    @Autowired FlowGraphValidator validator;
    @Autowired FlowGraphInterpreter interpreter;
    @Autowired LifecycleWorkflowRegistry registry;
    @Autowired WorkflowExecutor executor;
    @Autowired AgentVersionService versions;
    @Autowired FlowTestSessionService sessions;

    private FlowGraph graph() throws Exception {
        return mapper.readValue(Path.of("console/src/examples/claims-sandbox.json").toFile(), FlowGraph.class);
    }
    private WorkflowContext context(Map<String,String> slots) {
        return new WorkflowContext("example-test", "example-session", "fictional-customer", CustomerVerification.VERIFIED, true, slots);
    }
    @Test void actualFrontendGraphValidatesAndCompletesHappyPath() throws Exception {
        FlowGraph graph = graph();
        validator.validate(graph);
        var context = context(Map.of("example_claim_request","fictional bumper damage", "example_policy_state","active", "example_damage","minor", "example_evidence","ready", "example_visit_slot","friday 11 am", "example_availability","available", "example_sms_consent","yes"));
        String node = null;
        int count = 0;
        while (true) {
            var result = interpreter.run(graph, node, context);
            assertThat(result.workflowResult().status()).isEqualTo(WorkflowStatus.COMPLETED);
            count++;
            if (result.flowComplete()) break;
            node = result.nextNodeId();
            assertThat(count).isLessThan(12);
        }
        assertThat(count).isEqualTo(10);
    }
    @Test void branchesCoverConsentAndSpecialistFallback() throws Exception {
        var graph = graph();
        for (var entry : Map.of("policy","example_policy_state", "triage","example_damage", "evidence","example_evidence", "reserve","example_availability").entrySet()) {
            String value = Map.of("policy","expired", "triage","injury", "evidence","missing", "reserve","unavailable").get(entry.getKey());
            assertThat(interpreter.run(graph, entry.getKey(), context(Map.of(entry.getValue(), value))).nextNodeId()).isEqualTo("specialist");
        }
        assertThat(interpreter.run(graph,"consent",context(Map.of("example_sms_consent","no"))).nextNodeId()).isEqualTo("close");
        assertThat(interpreter.run(graph,"specialist",context(Map.of())).flowComplete()).isTrue();
    }
    @Test void verificationConfirmationAndInvalidInputCannotBeSkipped() {
        var anonymous = new WorkflowContext("example-test","s","c",CustomerVerification.ANONYMOUS,false,Map.of());
        assertThat(executor.run(registry.find("example_claim_identity").orElseThrow(),anonymous).status()).isEqualTo(WorkflowStatus.NEEDS_VERIFICATION);
        var unconfirmed = new WorkflowContext("example-test","s","c",CustomerVerification.VERIFIED,false,Map.of("example_visit_slot","friday 11 am"));
        assertThat(executor.run(registry.find("example_claim_schedule").orElseThrow(),unconfirmed).status()).isEqualTo(WorkflowStatus.NEEDS_CONFIRMATION);
        assertThat(executor.run(registry.find("example_claim_policy").orElseThrow(),context(Map.of("example_policy_state","unknown"))).status()).isEqualTo(WorkflowStatus.NEEDS_INPUT);
    }
    @Test void exampleCanBeSavedButCannotBePublished() throws Exception {
        var agent = versions.createAgent("example-publish-test", "Claims sandbox", "insurance");
        var draft = versions.createConversationFlowVersion(agent, graph());
        assertThat(draft.getStatus()).isEqualTo(AgentVersionStatus.DRAFT);
        assertThatThrownBy(() -> versions.publish(draft, "test")).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Sandbox example");
        assertThat(draft.getStatus()).isEqualTo(AgentVersionStatus.DRAFT);
    }
    @Test void normalSinglePromptPublishingIsUnchanged() {
        var agent = versions.createAgent("normal-publish-test", "Normal agent", "insurance");
        var draft = versions.createSinglePromptVersion(agent, "Answer policy questions using verified information.");
        var staged = versions.promote(draft, AgentVersionStatus.STAGING, "test");
        assertThat(versions.publish(staged, "test").getStatus()).isEqualTo(AgentVersionStatus.PRODUCTION);
    }
    @Test void previewCanCompleteTheExampleThroughRealConversationalTurns() throws Exception {
        var agent = versions.createAgent("example-preview-test", "Claims sandbox", "insurance");
        var draft = versions.createConversationFlowVersion(agent, graph());
        String session = sessions.start(agent.getTenantId(), agent.getAgentId(), draft.getVersionId());
        var answers = Map.of("example_claim_request","fictional bumper damage", "example_policy_state","active", "example_damage","minor", "example_evidence","ready", "example_visit_slot","friday 11 am", "example_availability","available", "example_sms_consent","yes");
        String reply = "Start sandbox";
        boolean complete = false;
        for (int turn = 0; turn < 30; turn++) {
            var result = sessions.turn(agent.getTenantId(), session, reply);
            if (result.flowComplete()) { complete = true; break; }
            reply = switch (result.workflowResult().status()) {
                case NEEDS_INPUT -> answers.get(result.workflowResult().missingSlots().getFirst());
                case NEEDS_CONFIRMATION -> "yes";
                case COMPLETED -> "continue";
                default -> throw new AssertionError("Unexpected status " + result.workflowResult().status());
            };
        }
        sessions.end(agent.getTenantId(), session);
        assertThat(complete).isTrue();
    }
}
