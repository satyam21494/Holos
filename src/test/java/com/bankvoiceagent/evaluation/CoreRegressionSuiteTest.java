package com.bankvoiceagent.evaluation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Runs the scripted conversation suite against the real agent. Uses the mock realtime provider and
 * the disabled inference port, so it costs nothing and needs no credentials.
 */
@SpringBootTest
class CoreRegressionSuiteTest {

    @Autowired
    private ScenarioRunner runner;

    @Test
    void everyCoreConversationBehaviourHolds() {
        EvaluationReport report = runner.runAll(CoreRegressionScenarios.all());

        // describe() names the failing step, why it failed, and what the agent actually said, so a
        // regression is diagnosable from CI output alone.
        assertThat(report.passed())
                .as("%n%s", report.describe())
                .isTrue();
    }

    @Test
    void theSuiteActuallyExercisesEveryScenario() {
        EvaluationReport report = runner.runAll(CoreRegressionScenarios.all());

        assertThat(report.outcomes()).hasSameSizeAs(CoreRegressionScenarios.all());
        assertThat(report.passingScenarioNames()).contains(
                "safety-hazard-beats-workflow",
                "card-block-requires-confirmation",
                "sensitive-digits-are-redacted"
        );
    }
}
