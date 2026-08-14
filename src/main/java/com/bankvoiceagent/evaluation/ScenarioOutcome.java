package com.bankvoiceagent.evaluation;

import java.time.Duration;
import java.util.List;

public record ScenarioOutcome(
        ConversationScenario scenario,
        List<StepOutcome> steps
) {

    public ScenarioOutcome {
        steps = steps == null ? List.of() : List.copyOf(steps);
    }

    public boolean passed() {
        return steps.stream().allMatch(StepOutcome::passed);
    }

    public Duration slowestTurn() {
        return steps.stream()
                .map(StepOutcome::latency)
                .max(Duration::compareTo)
                .orElse(Duration.ZERO);
    }

    /** Human-readable failure report, quoting the step that broke and why. */
    public String describeFailures() {
        StringBuilder report = new StringBuilder();
        for (StepOutcome step : steps) {
            if (step.passed()) {
                continue;
            }
            report.append("  step ").append(step.index())
                    .append(" (").append(step.step().kind()).append(" \"")
                    .append(step.step().input()).append("\")\n");
            step.failures().forEach(failure -> report.append("    - ").append(failure).append('\n'));
            report.append("    agent said: ").append(step.spokenText()).append('\n');
        }
        return report.toString();
    }
}
