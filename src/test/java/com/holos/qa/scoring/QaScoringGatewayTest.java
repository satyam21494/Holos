package com.holos.qa.scoring;

import static org.assertj.core.api.Assertions.assertThat;

import com.holos.qa.RubricCriterion;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * Every safety property of this model boundary is asserted here — the same reasoning
 * {@code PostCallExtractionGatewayTest} states for its own gateway: if one of these fails, a model
 * has gained influence over a stored QA score it is not supposed to have.
 */
class QaScoringGatewayTest {

    private static final RubricCriterion IDENTITY_VERIFIED =
            new RubricCriterion("identity_verified", "Verified identity?", 2.0, 5);
    private static final RubricCriterion RESOLVED_ISSUE =
            new RubricCriterion("resolved_issue", "Resolved the issue?", 3.0, 3);

    private static final List<TranscriptLine> TRANSCRIPT = List.of(
            new TranscriptLine(1, "customer", "I need help with my account."),
            new TranscriptLine(2, "agent", "Sure, let me verify your identity first."),
            new TranscriptLine(3, "customer", "Okay, here is my reference number."),
            new TranscriptLine(4, "agent", "Verified. Your issue is now resolved.")
    );

    @Test
    void isDisabledByDefaultSoNoModelIsEverConsulted() {
        AtomicInteger calls = new AtomicInteger();
        QaScoringGateway gateway = gateway(disabled(), propose(Map.of(), calls));

        QaScoringResult result = gateway.evaluate(List.of(IDENTITY_VERIFIED), TRANSCRIPT);

        assertThat(result.criterionResults()).isEmpty();
        assertThat(calls).hasValue(0);
    }

    @Test
    void anEmptyCriteriaListOrEmptyTranscriptIsNeverSentToAProvider() {
        AtomicInteger calls = new AtomicInteger();
        QaScoringGateway gateway = gateway(enabled(), propose(Map.of(), calls));

        gateway.evaluate(List.of(), TRANSCRIPT);
        gateway.evaluate(List.of(IDENTITY_VERIFIED), List.of());

        assertThat(calls).hasValue(0);
    }

    @Test
    void acceptsAWellFormedScoreWithValidEvidence() {
        QaScoringGateway gateway = gateway(enabled(), propose(Map.of(
                "identity_verified", new RawCriterionScore("5", "2", "verified on line 2")
        ), new AtomicInteger()));

        QaScoringResult result = gateway.evaluate(List.of(IDENTITY_VERIFIED), TRANSCRIPT);

        assertThat(result.criterionResults()).containsEntry("identity_verified", new CriterionResult(5, 2));
    }

    @Test
    void discardsAScoreForACriterionTheRubricNeverDeclared() {
        QaScoringGateway gateway = gateway(enabled(), propose(Map.of(
                "not_a_declared_criterion", new RawCriterionScore("5", "2", "whatever")
        ), new AtomicInteger()));

        QaScoringResult result = gateway.evaluate(List.of(IDENTITY_VERIFIED), TRANSCRIPT);

        assertThat(result.criterionResults()).isEmpty();
    }

    @Test
    void discardsAScoreAboveItsOwnCriterionsMaxScore() {
        QaScoringGateway gateway = gateway(enabled(), propose(Map.of(
                "resolved_issue", new RawCriterionScore("5", "4", "over the max of 3")
        ), new AtomicInteger()));

        QaScoringResult result = gateway.evaluate(List.of(RESOLVED_ISSUE), TRANSCRIPT);

        assertThat(result.criterionResults()).doesNotContainKey("resolved_issue");
    }

    @Test
    void discardsANegativeScore() {
        QaScoringGateway gateway = gateway(enabled(), propose(Map.of(
                "identity_verified", new RawCriterionScore("-1", "2", "negative")
        ), new AtomicInteger()));

        QaScoringResult result = gateway.evaluate(List.of(IDENTITY_VERIFIED), TRANSCRIPT);

        assertThat(result.criterionResults()).doesNotContainKey("identity_verified");
    }

    @Test
    void discardsANonNumericScore() {
        QaScoringGateway gateway = gateway(enabled(), propose(Map.of(
                "identity_verified", new RawCriterionScore("great job", "2", "not a number")
        ), new AtomicInteger()));

        QaScoringResult result = gateway.evaluate(List.of(IDENTITY_VERIFIED), TRANSCRIPT);

        assertThat(result.criterionResults()).doesNotContainKey("identity_verified");
    }

    @Test
    void discardsAScoreWhoseEvidenceLineDoesNotExistInTheTranscriptThatWasSent() {
        QaScoringGateway gateway = gateway(enabled(), propose(Map.of(
                "identity_verified", new RawCriterionScore("5", "99", "hallucinated line")
        ), new AtomicInteger()));

        QaScoringResult result = gateway.evaluate(List.of(IDENTITY_VERIFIED), TRANSCRIPT);

        assertThat(result.criterionResults()).doesNotContainKey("identity_verified");
    }

    @Test
    void discardsAScoreWithNoEvidenceAtAllRatherThanKeepingTheScoreUngrounded() {
        QaScoringGateway gateway = gateway(enabled(), propose(Map.of(
                "identity_verified", new RawCriterionScore("5", null, "no evidence given")
        ), new AtomicInteger()));

        QaScoringResult result = gateway.evaluate(List.of(IDENTITY_VERIFIED), TRANSCRIPT);

        assertThat(result.criterionResults()).doesNotContainKey("identity_verified");
    }

    @Test
    void aTruncatedTranscriptsLinesRemainValidEvidenceAndNothingBeyondThem() {
        QaScoringProperties properties = enabled();
        properties.setMaxTranscriptCharacters(40);
        StringBuilder seenLines = new StringBuilder();
        QaScoringGateway gateway = gateway(properties, request -> {
            request.transcript().forEach(line -> seenLines.append(line.sequenceNumber()));
            return Optional.empty();
        });

        gateway.evaluate(List.of(IDENTITY_VERIFIED), TRANSCRIPT);

        assertThat(seenLines.toString()).isNotEqualTo("1234");
        assertThat(seenLines.length()).isGreaterThan(0);
    }

    @Test
    void abandonsASlowProviderAndReturnsAnEmptyResult() {
        QaScoringProperties properties = enabled();
        properties.setTimeout(Duration.ofMillis(50));
        QaScoringGateway gateway = gateway(properties, request -> {
            try {
                Thread.sleep(2000);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
            return Optional.of(new QaScoringProposal(Map.of(
                    "identity_verified", new RawCriterionScore("5", "2", "too slow"))));
        });

        QaScoringResult result = gateway.evaluate(List.of(IDENTITY_VERIFIED), TRANSCRIPT);

        assertThat(result.criterionResults()).isEmpty();
    }

    @Test
    void degradesToAnEmptyResultWhenTheProviderThrows() {
        QaScoringGateway gateway = gateway(enabled(), request -> {
            throw new IllegalStateException("provider exploded");
        });

        QaScoringResult result = gateway.evaluate(List.of(IDENTITY_VERIFIED), TRANSCRIPT);

        assertThat(result.criterionResults()).isEmpty();
    }

    @Test
    void callsTheProviderAtMostOncePerEvaluation() {
        AtomicInteger calls = new AtomicInteger();
        QaScoringGateway gateway = gateway(enabled(), propose(Map.of(
                "identity_verified", new RawCriterionScore("5", "2", "fine")
        ), calls));

        gateway.evaluate(List.of(IDENTITY_VERIFIED), TRANSCRIPT);

        assertThat(calls).hasValue(1);
    }

    private QaScoringProperties enabled() {
        QaScoringProperties properties = new QaScoringProperties();
        properties.setProvider("fake");
        return properties;
    }

    private QaScoringProperties disabled() {
        return new QaScoringProperties();
    }

    private QaScoringGateway gateway(QaScoringProperties properties, FakePort port) {
        return new QaScoringGateway(port, properties, Executors.newCachedThreadPool());
    }

    private FakePort propose(Map<String, RawCriterionScore> scores, AtomicInteger calls) {
        return request -> {
            calls.incrementAndGet();
            return Optional.of(new QaScoringProposal(scores));
        };
    }

    @FunctionalInterface
    private interface FakePort extends QaScoringPort {

        Optional<QaScoringProposal> scoreFake(QaScoringRequest request);

        @Override
        default Optional<QaScoringProposal> score(QaScoringRequest request) {
            return scoreFake(request);
        }

        @Override
        default String providerName() {
            return "fake";
        }
    }
}
