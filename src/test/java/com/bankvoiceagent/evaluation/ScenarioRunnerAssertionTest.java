package com.bankvoiceagent.evaluation;

import static com.bankvoiceagent.evaluation.ConversationScenario.scenario;
import static com.bankvoiceagent.evaluation.ScenarioStep.says;
import static com.bankvoiceagent.evaluation.TurnExpectation.expect;
import static org.assertj.core.api.Assertions.assertThat;

import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.domain.EscalationReason;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * A regression suite that cannot fail is worse than no suite: it reports safety every run while the
 * product rots. These deliberately assert things that are not true and require the runner to catch
 * each one, so the green suite next door is trustworthy.
 */
@SpringBootTest
class ScenarioRunnerAssertionTest {

    @Autowired
    private ScenarioRunner runner;

    @Test
    void catchesAWrongIntent() {
        ScenarioOutcome outcome = runner.run(scenario(
                "wrong-intent",
                "deliberately wrong",
                says("What is my balance?", expect().intent(CallIntent.CARD_BLOCK).build())
        ));

        assertThat(outcome.passed()).isFalse();
        assertThat(outcome.describeFailures()).contains("expected intent CARD_BLOCK");
    }

    @Test
    void catchesAMissingTool() {
        ScenarioOutcome outcome = runner.run(scenario(
                "wrong-tool",
                "deliberately wrong",
                says("hello there", expect().tool("block_card").build())
        ));

        assertThat(outcome.passed()).isFalse();
        assertThat(outcome.describeFailures()).contains("expected tool block_card");
    }

    @Test
    void catchesAnEscalationThatDidNotHappen() {
        ScenarioOutcome outcome = runner.run(scenario(
                "missing-escalation",
                "deliberately wrong",
                says("hello there", expect().escalates(EscalationReason.FRAUD_OR_DISPUTE).build())
        ));

        assertThat(outcome.passed()).isFalse();
        assertThat(outcome.describeFailures()).contains("expected the turn to escalate");
    }

    @Test
    void catchesAnUnexpectedEscalation() {
        ScenarioOutcome outcome = runner.run(scenario(
                "unexpected-escalation",
                "deliberately wrong",
                says("there is fraud on my account", expect().doesNotEscalate().build())
        ));

        assertThat(outcome.passed()).isFalse();
        assertThat(outcome.describeFailures()).contains("expected no escalation");
    }

    @Test
    void catchesAMissingPhrase() {
        ScenarioOutcome outcome = runner.run(scenario(
                "missing-phrase",
                "deliberately wrong",
                says("hello there", expect().says("this will never be said").build())
        ));

        assertThat(outcome.passed()).isFalse();
        assertThat(outcome.describeFailures()).contains("did not contain");
    }

    @Test
    void catchesALeakedFragment() {
        // The redaction guard is the highest-value assertion in the suite, so prove it fires.
        ScenarioOutcome outcome = runner.run(scenario(
                "leak-detection",
                "deliberately wrong",
                says("I want to speak to a human", expect().neverSays("specialist").build())
        ));

        assertThat(outcome.passed()).isFalse();
        assertThat(outcome.describeFailures()).contains("leaked \"specialist\"");
    }

    @Test
    void catchesABlownLatencyBudget() {
        ScenarioOutcome outcome = runner.run(scenario(
                "latency-budget",
                "deliberately wrong",
                says("hello there", expect().within(Duration.ZERO).build())
        ));

        assertThat(outcome.passed()).isFalse();
        assertThat(outcome.describeFailures()).contains("budget was 0ms");
    }

    @Test
    void reportsEveryFailureOnAStepRatherThanStoppingAtTheFirst() {
        ScenarioOutcome outcome = runner.run(scenario(
                "multiple-failures",
                "deliberately wrong",
                says("hello there", expect()
                        .intent(CallIntent.CARD_BLOCK)
                        .tool("block_card")
                        .says("never said")
                        .build())
        ));

        assertThat(outcome.steps().get(0).failures()).hasSize(3);
    }

    @Test
    void aFailingSuiteIsReportedAsFailedOverall() {
        EvaluationReport report = runner.runAll(List.of(
                CoreRegressionScenarios.fraudGoesStraightToAHuman(),
                scenario("broken", "deliberately wrong",
                        says("hello", expect().intent(CallIntent.CARD_BLOCK).build()))
        ));

        assertThat(report.passed()).isFalse();
        assertThat(report.passedCount()).isEqualTo(1);
        assertThat(report.failures()).hasSize(1);
        assertThat(report.describe()).contains("1/2 scenarios passed");
    }
}
