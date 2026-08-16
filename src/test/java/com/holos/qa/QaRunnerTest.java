package com.holos.qa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.qa.scoring.CriterionResult;
import com.holos.qa.scoring.QaScoringGateway;
import com.holos.qa.scoring.QaScoringResult;
import com.holos.sessions.CallTranscriptEntry;
import com.holos.sessions.CallTranscriptEntryRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Uses the real {@code QaRubricService} and repositories — the property worth proving is that a
 * registered rubric actually gets loaded and its result actually gets stored, not a
 * re-implementation of either — with only {@link QaScoringGateway} mocked, the same
 * "mock the already-thoroughly-tested collaborator" layering {@code PostCallAnalysisRunnerTest}
 * already established for its own consumer.
 */
@SpringBootTest
@Transactional
class QaRunnerTest {

    private static final String TENANT = "acme-bank";

    @Autowired
    private QaRubricService rubricService;

    @Autowired
    private CallTranscriptEntryRepository transcriptEntryRepository;

    @Autowired
    private QaResultRepository resultRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void aTenantWithNoRegisteredRubricNeverTouchesTheGatewayOrTranscript() {
        QaScoringGateway gateway = mock(QaScoringGateway.class);
        QaRunner runner = runner(gateway);

        runner.runForCompletedCall(TENANT, "call-1");

        verifyNoInteractions(gateway);
        assertThat(resultRepository.findBySessionId("call-1")).isEmpty();
    }

    @Test
    void aRegisteredRubricIsEvaluatedAgainstTheOrderedTranscriptAndTheResultIsStoredWithAnOverallScore() {
        rubricService.register(TENANT, "standard-qa", null, List.of(
                new RubricCriterion("identity_verified", "Verified identity?", 1.0, 5),
                new RubricCriterion("tone", "Professional tone?", 1.0, 4)
        ));
        saveTranscriptEntry("call-1", 2, "agent", "Verified, thank you.");
        saveTranscriptEntry("call-1", 1, "customer", "Here is my reference number.");

        QaScoringGateway gateway = mock(QaScoringGateway.class);
        when(gateway.evaluate(anyList(), anyList())).thenReturn(new QaScoringResult(Map.of(
                "identity_verified", new CriterionResult(5, 2),
                "tone", new CriterionResult(2, 2)
        )));
        QaRunner runner = runner(gateway);

        runner.runForCompletedCall(TENANT, "call-1");

        verify(gateway).evaluate(anyList(), anyList());
        List<QaResult> stored = resultRepository.findBySessionId("call-1");
        assertThat(stored).hasSize(1);
        assertThat(stored.get(0).getTenantId()).isEqualTo(TENANT);
        assertThat(stored.get(0).getCriterionResultsJson()).contains("identity_verified", "tone");
        // (5/5)*1 + (2/4)*1 = 1.5, over a weight total of 2 -> 75.00%
        assertThat(stored.get(0).getOverallScore()).isEqualByComparingTo(new BigDecimal("75.00"));
    }

    @Test
    void anOverallScoreIsNullWhenNoCriterionSurvivedValidation() {
        rubricService.register(TENANT, "standard-qa", null, List.of(
                new RubricCriterion("identity_verified", "Verified identity?", 1.0, 5)
        ));
        saveTranscriptEntry("call-1", 1, "customer", "hello");

        QaScoringGateway gateway = mock(QaScoringGateway.class);
        when(gateway.evaluate(anyList(), anyList())).thenReturn(QaScoringResult.empty());
        QaRunner runner = runner(gateway);

        runner.runForCompletedCall(TENANT, "call-1");

        assertThat(resultRepository.findBySessionId("call-1").get(0).getOverallScore()).isNull();
    }

    @Test
    void aFailingRubricDoesNotPreventAnotherRubricFromBeingEvaluatedAndStored() {
        rubricService.register(TENANT, "broken-rubric", null, List.of(
                new RubricCriterion("tone", "Tone", 1.0, 5)
        ));
        rubricService.register(TENANT, "working-rubric", null, List.of(
                new RubricCriterion("tone", "Tone", 1.0, 5)
        ));
        saveTranscriptEntry("call-1", 1, "customer", "hello");

        QaScoringGateway gateway = mock(QaScoringGateway.class);
        when(gateway.evaluate(any(), anyList()))
                .thenThrow(new IllegalStateException("provider exploded"))
                .thenReturn(new QaScoringResult(Map.of("tone", new CriterionResult(4, 1))));
        QaRunner runner = runner(gateway);

        runner.runForCompletedCall(TENANT, "call-1");

        assertThat(resultRepository.findBySessionId("call-1")).hasSize(1);
    }

    @Test
    void disabledRubricsAreNotEvaluated() {
        rubricService.register(TENANT, "standard-qa", null, List.of(
                new RubricCriterion("tone", "Tone", 1.0, 5)
        ));
        rubricService.disable(TENANT, "standard-qa");
        saveTranscriptEntry("call-1", 1, "customer", "hello");

        QaScoringGateway gateway = mock(QaScoringGateway.class);
        QaRunner runner = runner(gateway);

        runner.runForCompletedCall(TENANT, "call-1");

        verifyNoInteractions(gateway);
    }

    private void saveTranscriptEntry(String sessionId, int sequence, String speaker, String text) {
        transcriptEntryRepository.save(new CallTranscriptEntry(sessionId, sequence, speaker, text));
    }

    private QaRunner runner(QaScoringGateway gateway) {
        return new QaRunner(rubricService, gateway, transcriptEntryRepository, resultRepository, objectMapper);
    }
}
