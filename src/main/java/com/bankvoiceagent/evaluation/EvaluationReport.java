package com.bankvoiceagent.evaluation;

import java.time.Duration;
import java.util.List;

/**
 * Aggregate result of a suite run. Comparable across agent or prompt versions: the same scenarios
 * run against two configurations produce two reports whose pass sets can be diffed to show exactly
 * which behaviours a change altered.
 */
public record EvaluationReport(List<ScenarioOutcome> outcomes) {

    public EvaluationReport {
        outcomes = outcomes == null ? List.of() : List.copyOf(outcomes);
    }

    public boolean passed() {
        return outcomes.stream().allMatch(ScenarioOutcome::passed);
    }

    public long passedCount() {
        return outcomes.stream().filter(ScenarioOutcome::passed).count();
    }

    public List<ScenarioOutcome> failures() {
        return outcomes.stream().filter(outcome -> !outcome.passed()).toList();
    }

    public Duration slowestTurn() {
        return outcomes.stream()
                .map(ScenarioOutcome::slowestTurn)
                .max(Duration::compareTo)
                .orElse(Duration.ZERO);
    }

    /** Names of scenarios that passed, for diffing one run against another. */
    public List<String> passingScenarioNames() {
        return outcomes.stream()
                .filter(ScenarioOutcome::passed)
                .map(outcome -> outcome.scenario().name())
                .sorted()
                .toList();
    }

    public String describe() {
        StringBuilder report = new StringBuilder()
                .append(passedCount()).append('/').append(outcomes.size())
                .append(" scenarios passed, slowest turn ")
                .append(slowestTurn().toMillis()).append("ms\n");
        for (ScenarioOutcome failure : failures()) {
            report.append("FAILED ").append(failure.scenario().name())
                    .append(" — ").append(failure.scenario().description()).append('\n')
                    .append(failure.describeFailures());
        }
        return report.toString();
    }
}
