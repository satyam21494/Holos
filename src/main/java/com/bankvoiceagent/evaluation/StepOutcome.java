package com.bankvoiceagent.evaluation;

import com.bankvoiceagent.domain.AgentTurn;
import java.time.Duration;
import java.util.List;

/**
 * What actually happened on one step, and every way it failed its expectations.
 *
 * <p>All failures for a step are collected rather than stopping at the first, so one run tells you
 * everything that is wrong instead of making you re-run to find the next problem.
 *
 * @param spokenText the redacted agent response, safe to print in a report
 */
public record StepOutcome(
        int index,
        ScenarioStep step,
        AgentTurn turn,
        String spokenText,
        Duration latency,
        List<String> failures
) {

    public StepOutcome {
        failures = failures == null ? List.of() : List.copyOf(failures);
    }

    public boolean passed() {
        return failures.isEmpty();
    }
}
