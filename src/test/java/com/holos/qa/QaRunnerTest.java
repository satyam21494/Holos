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
import java.time.Duration;
import java.time.Instant;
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
    private static final Duration A_TYPICAL_CALL = Duration.ofSeconds(120);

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

        runner.runForCompletedCall(TENANT, "call-1", A_TYPICAL_CALL);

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

        runner.runForCompletedCall(TENANT, "call-1", A_TYPICAL_CALL);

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

        runner.runForCompletedCall(TENANT, "call-1", A_TYPICAL_CALL);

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

        runner.runForCompletedCall(TENANT, "call-1", A_TYPICAL_CALL);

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

        runner.runForCompletedCall(TENANT, "call-1", A_TYPICAL_CALL);

        verifyNoInteractions(gateway);
    }

    @Test
    void aRubricWithNoSamplingConfiguredEvaluatesEveryCallUnchanged() {
        rubricService.register(TENANT, "standard-qa", null, List.of(
                new RubricCriterion("tone", "Tone", 1.0, 5)
        ));
        saveTranscriptEntry("call-1", 1, "customer", "hello");

        QaScoringGateway gateway = mock(QaScoringGateway.class);
        when(gateway.evaluate(anyList(), anyList()))
                .thenReturn(new QaScoringResult(Map.of("tone", new CriterionResult(4, 1))));

        runner(gateway).runForCompletedCall(TENANT, "call-1", Duration.ofSeconds(1));

        assertThat(resultRepository.findBySessionId("call-1")).hasSize(1);
    }

    @Test
    void aCallShorterThanTheConfiguredMinimumDurationIsSkipped() {
        rubricService.register(TENANT, "standard-qa", null, List.of(
                new RubricCriterion("tone", "Tone", 1.0, 5)
        ));
        rubricService.configureSampling(TENANT, "standard-qa", null, 60, null, null);
        saveTranscriptEntry("call-1", 1, "customer", "hello");

        QaScoringGateway gateway = mock(QaScoringGateway.class);
        runner(gateway).runForCompletedCall(TENANT, "call-1", Duration.ofSeconds(30));

        verifyNoInteractions(gateway);
        assertThat(resultRepository.findBySessionId("call-1")).isEmpty();
    }

    @Test
    void aCallAtOrAboveTheConfiguredMinimumDurationIsEvaluated() {
        rubricService.register(TENANT, "standard-qa", null, List.of(
                new RubricCriterion("tone", "Tone", 1.0, 5)
        ));
        rubricService.configureSampling(TENANT, "standard-qa", null, 60, null, null);
        saveTranscriptEntry("call-1", 1, "customer", "hello");

        QaScoringGateway gateway = mock(QaScoringGateway.class);
        when(gateway.evaluate(anyList(), anyList()))
                .thenReturn(new QaScoringResult(Map.of("tone", new CriterionResult(4, 1))));

        runner(gateway).runForCompletedCall(TENANT, "call-1", Duration.ofSeconds(60));

        assertThat(resultRepository.findBySessionId("call-1")).hasSize(1);
    }

    @Test
    void aCallOutsideTheEffectiveWindowIsSkipped() {
        rubricService.register(TENANT, "standard-qa", null, List.of(
                new RubricCriterion("tone", "Tone", 1.0, 5)
        ));
        Instant farFuture = Instant.now().plusSeconds(3600);
        rubricService.configureSampling(TENANT, "standard-qa", null, null, farFuture, null);
        saveTranscriptEntry("call-1", 1, "customer", "hello");

        QaScoringGateway gateway = mock(QaScoringGateway.class);
        runner(gateway).runForCompletedCall(TENANT, "call-1", A_TYPICAL_CALL);

        verifyNoInteractions(gateway);
    }

    @Test
    void aSampleRateOfOneHundredEvaluatesEveryCall() {
        rubricService.register(TENANT, "standard-qa", null, List.of(
                new RubricCriterion("tone", "Tone", 1.0, 5)
        ));
        rubricService.configureSampling(TENANT, "standard-qa", 100, null, null, null);
        saveTranscriptEntry("call-1", 1, "customer", "hello");

        QaScoringGateway gateway = mock(QaScoringGateway.class);
        when(gateway.evaluate(anyList(), anyList()))
                .thenReturn(new QaScoringResult(Map.of("tone", new CriterionResult(4, 1))));

        runner(gateway).runForCompletedCall(TENANT, "call-1", A_TYPICAL_CALL);

        assertThat(resultRepository.findBySessionId("call-1")).hasSize(1);
    }

    @Test
    void theSampleRateDecisionIsDeterministicPerSessionId() {
        rubricService.register(TENANT, "standard-qa", null, List.of(
                new RubricCriterion("tone", "Tone", 1.0, 5)
        ));
        // A session id whose hash bucket is guaranteed out of a 1% sample.
        int bucket = Math.floorMod("call-deterministic".hashCode(), 100);
        rubricService.configureSampling(TENANT, "standard-qa", 1, null, null, null);
        saveTranscriptEntry("call-deterministic", 1, "customer", "hello");

        QaScoringGateway gateway = mock(QaScoringGateway.class);
        when(gateway.evaluate(anyList(), anyList()))
                .thenReturn(new QaScoringResult(Map.of("tone", new CriterionResult(4, 1))));

        runner(gateway).runForCompletedCall(TENANT, "call-deterministic", A_TYPICAL_CALL);
        runner(gateway).runForCompletedCall(TENANT, "call-deterministic", A_TYPICAL_CALL);

        // Both runs must agree, whichever side of the 1% threshold this particular id's hash falls on.
        boolean expectedSampledIn = bucket < 1;
        List<QaResult> stored = resultRepository.findBySessionId("call-deterministic");
        assertThat(stored).hasSize(expectedSampledIn ? 2 : 0);
    }

    private void saveTranscriptEntry(String sessionId, int sequence, String speaker, String text) {
        transcriptEntryRepository.save(new CallTranscriptEntry(sessionId, sequence, speaker, text));
    }

    private QaRunner runner(QaScoringGateway gateway) {
        return new QaRunner(rubricService, gateway, transcriptEntryRepository, resultRepository, objectMapper);
    }
}
