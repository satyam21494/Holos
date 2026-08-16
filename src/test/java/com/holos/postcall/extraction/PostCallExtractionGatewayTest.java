package com.holos.postcall.extraction;

import static org.assertj.core.api.Assertions.assertThat;

import com.holos.postcall.AnalysisField;
import com.holos.postcall.AnalysisFieldType;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * Every safety property of this model boundary is asserted here — the same reasoning
 * {@code IntentInferenceGatewayTest} states for its own gateway: if one of these fails, a model has
 * gained influence over a stored analysis result it is not supposed to have.
 */
class PostCallExtractionGatewayTest {

    private static final AnalysisField OFFERED_REFUND =
            new AnalysisField("offered_refund", "Offered a refund?", AnalysisFieldType.BOOLEAN, List.of());
    private static final AnalysisField HOLD_MINUTES =
            new AnalysisField("hold_minutes", "Hold time in minutes", AnalysisFieldType.NUMBER, List.of());
    private static final AnalysisField REASON =
            new AnalysisField("reason", "Reason given", AnalysisFieldType.TEXT, List.of());
    private static final AnalysisField OUTCOME = new AnalysisField(
            "outcome", "Outcome", AnalysisFieldType.SELECTOR, List.of("resolved", "escalated", "abandoned"));

    @Test
    void isDisabledByDefaultSoNoModelIsEverConsulted() {
        AtomicInteger calls = new AtomicInteger();
        PostCallExtractionGateway gateway = gateway(disabled(), propose(Map.of("offered_refund", "true"), calls));

        ExtractionResult result = gateway.evaluate(List.of(OFFERED_REFUND), "transcript text");

        assertThat(result.fieldValues()).isEmpty();
        assertThat(calls).hasValue(0);
    }

    @Test
    void anEmptyFieldListIsNeverSentToAProvider() {
        AtomicInteger calls = new AtomicInteger();
        PostCallExtractionGateway gateway = gateway(enabled(), propose(Map.of(), calls));

        ExtractionResult result = gateway.evaluate(List.of(), "transcript text");

        assertThat(result.fieldValues()).isEmpty();
        assertThat(calls).hasValue(0);
    }

    @Test
    void acceptsAWellFormedValueForEachFieldType() {
        PostCallExtractionGateway gateway = gateway(enabled(), propose(Map.of(
                "offered_refund", "true",
                "hold_minutes", "12.5",
                "reason", "customer wanted a refund",
                "outcome", "resolved"
        ), new AtomicInteger()));

        ExtractionResult result = gateway.evaluate(
                List.of(OFFERED_REFUND, HOLD_MINUTES, REASON, OUTCOME), "transcript text");

        assertThat(result.fieldValues())
                .containsEntry("offered_refund", "true")
                .containsEntry("hold_minutes", "12.5")
                .containsEntry("reason", "customer wanted a refund")
                .containsEntry("outcome", "resolved");
    }

    @Test
    void discardsAKeyTheSchemaNeverDeclared() {
        PostCallExtractionGateway gateway = gateway(
                enabled(), propose(Map.of("not_a_declared_field", "whatever"), new AtomicInteger()));

        ExtractionResult result = gateway.evaluate(List.of(OFFERED_REFUND), "transcript text");

        assertThat(result.fieldValues()).isEmpty();
    }

    @Test
    void discardsANonBooleanValueForABooleanField() {
        PostCallExtractionGateway gateway = gateway(
                enabled(), propose(Map.of("offered_refund", "maybe"), new AtomicInteger()));

        ExtractionResult result = gateway.evaluate(List.of(OFFERED_REFUND), "transcript text");

        assertThat(result.fieldValues()).doesNotContainKey("offered_refund");
    }

    @Test
    void discardsANonNumericValueForANumberField() {
        PostCallExtractionGateway gateway = gateway(
                enabled(), propose(Map.of("hold_minutes", "about ten"), new AtomicInteger()));

        ExtractionResult result = gateway.evaluate(List.of(HOLD_MINUTES), "transcript text");

        assertThat(result.fieldValues()).doesNotContainKey("hold_minutes");
    }

    @Test
    void discardsASelectorValueOutsideItsClosedOptionList() {
        PostCallExtractionGateway gateway = gateway(
                enabled(), propose(Map.of("outcome", "somewhat resolved"), new AtomicInteger()));

        ExtractionResult result = gateway.evaluate(List.of(OUTCOME), "transcript text");

        assertThat(result.fieldValues()).doesNotContainKey("outcome");
    }

    @Test
    void discardsABlankValue() {
        PostCallExtractionGateway gateway = gateway(
                enabled(), propose(Map.of("reason", "   "), new AtomicInteger()));

        ExtractionResult result = gateway.evaluate(List.of(REASON), "transcript text");

        assertThat(result.fieldValues()).doesNotContainKey("reason");
    }

    @Test
    void abandonsASlowProviderAndReturnsAnEmptyResult() {
        PostCallExtractionProperties properties = enabled();
        properties.setTimeout(Duration.ofMillis(50));
        PostCallExtractionGateway gateway = gateway(properties, request -> {
            try {
                Thread.sleep(2000);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
            return Optional.of(new ExtractionProposal(Map.of("offered_refund", "true"), "too slow"));
        });

        ExtractionResult result = gateway.evaluate(List.of(OFFERED_REFUND), "transcript text");

        assertThat(result.fieldValues()).isEmpty();
    }

    @Test
    void degradesToAnEmptyResultWhenTheProviderThrows() {
        PostCallExtractionGateway gateway = gateway(enabled(), request -> {
            throw new IllegalStateException("provider exploded");
        });

        ExtractionResult result = gateway.evaluate(List.of(OFFERED_REFUND), "transcript text");

        assertThat(result.fieldValues()).isEmpty();
    }

    @Test
    void truncatesTheTranscriptBeforeItLeavesTheProcess() {
        PostCallExtractionProperties properties = enabled();
        properties.setMaxTranscriptCharacters(20);
        StringBuilder seen = new StringBuilder();
        PostCallExtractionGateway gateway = gateway(properties, request -> {
            seen.append(request.redactedTranscript());
            return Optional.empty();
        });

        gateway.evaluate(List.of(OFFERED_REFUND), "x".repeat(500));

        assertThat(seen.length()).isEqualTo(20);
    }

    @Test
    void callsTheProviderAtMostOncePerEvaluation() {
        AtomicInteger calls = new AtomicInteger();
        PostCallExtractionGateway gateway = gateway(enabled(), propose(Map.of("offered_refund", "true"), calls));

        gateway.evaluate(List.of(OFFERED_REFUND), "transcript text");

        assertThat(calls).hasValue(1);
    }

    private PostCallExtractionProperties enabled() {
        PostCallExtractionProperties properties = new PostCallExtractionProperties();
        properties.setProvider("fake");
        return properties;
    }

    private PostCallExtractionProperties disabled() {
        return new PostCallExtractionProperties();
    }

    private PostCallExtractionGateway gateway(PostCallExtractionProperties properties, FakePort port) {
        return new PostCallExtractionGateway(port, properties, Executors.newCachedThreadPool());
    }

    private FakePort propose(Map<String, String> values, AtomicInteger calls) {
        return request -> {
            calls.incrementAndGet();
            return Optional.of(new ExtractionProposal(values, "fake rationale"));
        };
    }

    @FunctionalInterface
    private interface FakePort extends PostCallExtractionPort {

        Optional<ExtractionProposal> extractFake(ExtractionEvaluationRequest request);

        @Override
        default Optional<ExtractionProposal> extract(ExtractionEvaluationRequest request) {
            return extractFake(request);
        }

        @Override
        default String providerName() {
            return "fake";
        }
    }
}
