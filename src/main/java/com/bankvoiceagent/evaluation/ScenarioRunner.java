package com.bankvoiceagent.evaluation;

import com.bankvoiceagent.domain.AgentTurn;
import com.bankvoiceagent.service.BankingVoiceAgentService;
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
 */
@Component
public class ScenarioRunner {

    private final BankingVoiceAgentService agentService;

    public ScenarioRunner(BankingVoiceAgentService agentService) {
        this.agentService = agentService;
    }

    public ScenarioOutcome run(ConversationScenario scenario) {
        String sessionId = "eval_" + scenario.name() + "_" + UUID.randomUUID();
        agentService.startSession(sessionId, scenario.caller(), "", "EVALUATION", scenario.tenantId());

        List<StepOutcome> outcomes = new ArrayList<>();
        try {
            int index = 0;
            for (ScenarioStep step : scenario.steps()) {
                outcomes.add(execute(sessionId, index++, step));
            }
        } finally {
            agentService.endSession(sessionId);
        }
        return new ScenarioOutcome(scenario, outcomes);
    }

    public EvaluationReport runAll(List<ConversationScenario> scenarios) {
        return new EvaluationReport(scenarios.stream().map(this::run).toList());
    }

    private StepOutcome execute(String sessionId, int index, ScenarioStep step) {
        long startedNanos = System.nanoTime();
        AgentTurn turn = switch (step.kind()) {
            case UTTERANCE -> agentService.handleCustomerUtterance(sessionId, step.input());
            case SECURE_OTP -> agentService.handleSecureOtp(sessionId, step.input());
            case VOICE_BIOMETRIC -> agentService.handleVoiceBiometricAssertion(sessionId, step.input());
        };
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
