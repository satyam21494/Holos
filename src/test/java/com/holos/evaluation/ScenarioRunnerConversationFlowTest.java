package com.holos.evaluation;

import static com.holos.evaluation.ConversationScenario.scenario;
import static com.holos.evaluation.ScenarioStep.entersOtp;
import static com.holos.evaluation.ScenarioStep.says;
import static com.holos.evaluation.TurnExpectation.expect;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentVersion;
import com.holos.agent.AgentVersionService;
import com.holos.agent.FlowGraph;
import com.holos.agent.FlowNode;
import com.holos.workflow.WorkflowPhase;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Wires the evaluation harness to the graph interpreter — the Stage 2 gap where "the interpreter
 * exists, nothing exercises it yet." Reuses the same real one-node {@code meter_reading_submission}
 * graph fixture as {@code ConversationFlowRunnerTest}, but drives it through {@link ScenarioRunner}
 * end to end instead of calling {@code ConversationFlowRunner} directly.
 *
 * <p>Deliberately does not pre-verify the simulated caller: {@link ScenarioRunner} starts its own
 * session internally via {@code BankingVoiceAgentService.startSession}, and nothing in the flow path
 * starts an OTP challenge for it (see {@code ConversationFlowRunner}'s own javadoc on that gap), so
 * there is no seam to inject a verified session from outside. The un-verified path is exercised
 * instead, and is itself real, honest coverage: intake still runs before the identity gate (the same
 * phase ordering {@code WorkflowExecutor} already guarantees for a hand-coded workflow), so it proves
 * slot collection through the interpreter and the identity gate correctly stopping the flow — not a
 * weaker substitute for the happy path, a different real behaviour that needed covering anyway.
 */
@SpringBootTest
@Transactional
class ScenarioRunnerConversationFlowTest {

    private static final String TENANT = "torrent-power";

    @Autowired
    private ScenarioRunner scenarioRunner;

    @Autowired
    private AgentVersionService agentVersionService;

    @Test
    void aFlowScenarioCollectsTheSlotThenStopsAtTheIdentityGate() {
        AgentVersion version = meterReadingFlowVersion();
        ConversationScenario flowScenario = scenario(
                "flow-meter-reading",
                "Exercises the graph interpreter through the evaluation harness.",
                says("", expect().says("reading on your meter").build()),
                says("48900", expect().says("verify your identity").build())
        ).forTenant(TENANT).throughFlow(version.getVersionId());

        ScenarioOutcome outcome = scenarioRunner.run(flowScenario);

        assertThat(outcome.passed()).as("%s", outcome.describeFailures()).isTrue();
    }

    @Test
    void expectedIntentIsHonestlyUnavailableOnAFlowScenario() {
        AgentVersion version = meterReadingFlowVersion();
        ConversationScenario flowScenario = scenario(
                "flow-meter-reading-intent-check",
                "A flow result has no CallIntent equivalent, so asserting one must fail, not pass silently.",
                says("", expect().intent(com.holos.domain.CallIntent.METER_READING).build())
        ).forTenant(TENANT).throughFlow(version.getVersionId());

        ScenarioOutcome outcome = scenarioRunner.run(flowScenario);

        assertThat(outcome.passed()).isFalse();
    }

    @Test
    void aNonUtteranceStepOnAFlowScenarioIsRejectedRatherThanMisrouted() {
        AgentVersion version = meterReadingFlowVersion();
        ConversationScenario flowScenario = scenario(
                "flow-meter-reading-otp-step",
                "Only UTTERANCE steps run through the interpreter today.",
                entersOtp("654321", expect().build())
        ).forTenant(TENANT).throughFlow(version.getVersionId());

        assertThatThrownBy(() -> scenarioRunner.run(flowScenario))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SECURE_OTP");
    }

    private AgentVersion meterReadingFlowVersion() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Meter reading agent", "utilities");
        FlowGraph graph = new FlowGraph(
                List.of(new FlowNode("submit", WorkflowPhase.INTAKE, "meter_reading_submission")),
                List.of()
        );
        return agentVersionService.createConversationFlowVersion(agent, graph);
    }
}
