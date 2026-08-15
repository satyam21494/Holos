package com.bankvoiceagent.evaluation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Drives the utilities pilot workflows through the real agent, by speech. Until this passed, the
 * workflows existed but no caller could reach them.
 */
@SpringBootTest
class UtilitiesPilotSuiteTest {

    @Autowired
    private ScenarioRunner runner;

    @Test
    void everyPilotConversationWorksEndToEnd() {
        EvaluationReport report = runner.runAll(UtilitiesPilotScenarios.all());

        assertThat(report.passed()).as("%n%s", report.describe()).isTrue();
    }
}
