package com.holos.evaluation;

import com.holos.agent.ConversationFlowRunner;
import com.holos.agent.FlowExecutionResult;
import com.holos.domain.AgentTurn;
import com.holos.domain.CallSession;
import com.holos.service.BankingVoiceAgentService;
import com.holos.workflow.WorkflowResult;
import com.holos.workflow.WorkflowStatus;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Drives a scripted conversation through the real agent and records what happened.
 *
 * <p>Deliberately exercises {@link BankingVoiceAgentService} rather than the pipeline in isolation:
 * the behaviours worth protecting — verification gating, confirmation, safety escalation, handoff —
 * are properties of the whole turn, and a framework that stubbed them out would pass while the
 * product broke.
 *
 * <p>Runs entirely on the mock realtime provider and the disabled inference port, so a regression
 * suite costs nothing and needs no credentials.
 *
 * <p>A scenario with a non-null {@link ConversationScenario#agentVersionId()} instead runs its
 * utterances through {@link ConversationFlowRunner} — the interpreter path — adapting the
 * {@link FlowExecutionResult} it returns into an {@link AgentTurn} so the same {@link #evaluate}
 * assertions apply to both paths. That adapter is honest about the structural gap between the two:
 * {@link WorkflowResult} has no {@code CallIntent} or {@code toolName} equivalent, so a flow scenario
 * that asserts {@code expectedIntent}/{@code expectedTool}/{@code expectedReason} fails loudly rather
 * than silently passing on a fabricated value.
 */
@Component
public class ScenarioRunner {

    private final BankingVoiceAgentService agentService;
    private final ConversationFlowRunner conversationFlowRunner;

    public ScenarioRunner(BankingVoiceAgentService agentService, ConversationFlowRunner conversationFlowRunner) {
        this.agentService = agentService;
        this.conversationFlowRunner = conversationFlowRunner;
    }

    public ScenarioOutcome run(ConversationScenario scenario) {
        String sessionId = "eval_" + scenario.name() + "_" + UUID.randomUUID();
        CallSession session =
                agentService.startSession(sessionId, scenario.caller(), "", "EVALUATION", scenario.tenantId());

        List<StepOutcome> outcomes = new ArrayList<>();
        try {
            int index = 0;
            for (ScenarioStep step : scenario.steps()) {
                outcomes.add(execute(scenario, session, index++, step));
            }
        } finally {
            agentService.endSession(sessionId);
        }
        return new ScenarioOutcome(scenario, outcomes);
    }

    public EvaluationReport runAll(List<ConversationScenario> scenarios) {
        return new EvaluationReport(scenarios.stream().map(this::run).toList());
    }

    private StepOutcome execute(ConversationScenario scenario, CallSession session, int index, ScenarioStep step) {
        long startedNanos = System.nanoTime();
        AgentTurn turn = scenario.agentVersionId() != null
                ? executeThroughFlow(scenario, session, step)
                : executeThroughAgentService(session.getSessionId(), step);
        Duration latency = Duration.ofNanos(System.nanoTime() - startedNanos);

        return new StepOutcome(
                index,
                step,
                turn,
                turn.text(),
                latency,
                evaluate(step.expectation(), turn, latency)
        );
    }

    private AgentTurn executeThroughAgentService(String sessionId, ScenarioStep step) {
        return switch (step.kind()) {
            case UTTERANCE -> agentService.handleCustomerUtterance(sessionId, step.input());
            case SECURE_OTP -> agentService.handleSecureOtp(sessionId, step.input());
            case VOICE_BIOMETRIC -> agentService.handleVoiceBiometricAssertion(sessionId, step.input());
        };
    }

    private AgentTurn executeThroughFlow(ConversationScenario scenario, CallSession session, ScenarioStep step) {
        if (step.kind() != ScenarioStep.Kind.UTTERANCE) {
            throw new IllegalArgumentException(
                    "Flow-driven scenario \"" + scenario.name() + "\" has a " + step.kind()
                            + " step — only UTTERANCE steps run through the graph interpreter today.");
        }
        FlowExecutionResult result = conversationFlowRunner.handleUtterance(
                session, scenario.agentVersionId(), step.input(), step.input());
        return toAgentTurn(result);
    }

    /** No {@code CallIntent}/{@code toolName}/{@code EscalationReason} equivalent exists on the flow
     * side — see this class's own javadoc — so those fields stay null rather than being guessed, even
     * when {@code status} is {@code HANDED_OFF} and {@code escalationRequired} is therefore true. */
    private AgentTurn toAgentTurn(FlowExecutionResult result) {
        boolean escalated = result.workflowResult().status() == WorkflowStatus.HANDED_OFF;
        return new AgentTurn(
                result.workflowResult().spokenMessage(),
                null,
                escalated,
                null,
                null,
                result.workflowResult().reference(),
                null
        );
    }

    private List<String> evaluate(TurnExpectation expectation, AgentTurn turn, Duration latency) {
        List<String> failures = new ArrayList<>();

        if (expectation.expectedIntent() != null && turn.intent() != expectation.expectedIntent()) {
            failures.add("expected intent " + expectation.expectedIntent() + " but got " + turn.intent());
        }
        if (expectation.expectedTool() != null && !expectation.expectedTool().equals(turn.toolName())) {
            failures.add("expected tool " + expectation.expectedTool() + " but got " + turn.toolName());
        }
        if (expectation.expectsEscalation() != null
                && expectation.expectsEscalation() != turn.escalationRequired()) {
            failures.add(expectation.expectsEscalation()
                    ? "expected the turn to escalate but it did not"
                    : "expected no escalation but the turn escalated ("
                            + turn.escalationReason() + ")");
        }
        if (expectation.expectedReason() != null && turn.escalationReason() != expectation.expectedReason()) {
            failures.add("expected escalation reason " + expectation.expectedReason()
                    + " but got " + turn.escalationReason());
        }

        String spoken = turn.text() == null ? "" : turn.text().toLowerCase(Locale.ROOT);
        for (String fragment : expectation.mustContain()) {
            if (!spoken.contains(fragment.toLowerCase(Locale.ROOT))) {
                failures.add("response did not contain \"" + fragment + "\"");
            }
        }
        for (String fragment : expectation.mustNotContain()) {
            if (spoken.contains(fragment.toLowerCase(Locale.ROOT))) {
                // The most valuable assertion in the suite: proof that sensitive input never
                // reaches the spoken response.
                failures.add("response leaked \"" + fragment + "\"");
            }
        }

        if (expectation.maxLatency() != null && latency.compareTo(expectation.maxLatency()) > 0) {
            failures.add("turn took " + latency.toMillis() + "ms, budget was "
                    + expectation.maxLatency().toMillis() + "ms");
        }
        return failures;
    }
}
