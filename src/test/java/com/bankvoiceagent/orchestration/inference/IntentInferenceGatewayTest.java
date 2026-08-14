package com.bankvoiceagent.orchestration.inference;

import static org.assertj.core.api.Assertions.assertThat;

import com.bankvoiceagent.config.AgentProperties;
import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.service.IntentDetection;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * Every safety property of the model boundary is asserted here. If one of these fails, a model has
 * gained influence it is not supposed to have.
 */
class IntentInferenceGatewayTest {

    private static final IntentDetection WEAK =
            new IntentDetection(CallIntent.GENERAL_SUPPORT, 0.45, "No workflow-specific phrase matched");
    private static final IntentDetection CONFIDENT =
            new IntentDetection(CallIntent.BALANCE_INQUIRY, 0.93, "Balance inquiry keywords detected");

    @Test
    void isDisabledByDefaultSoNoModelIsEverConsulted() {
        AtomicInteger calls = new AtomicInteger();
        IntentInferenceGateway gateway = gateway(
                new AgentProperties(),
                propose(CallIntent.BRANCH_OR_ATM, 0.9, calls)
        );

        assertThat(refine(gateway, WEAK)).isEqualTo(WEAK);
        assertThat(calls).hasValue(0);
    }

    @Test
    void isNotConsultedWhenDeterministicMatchingIsAlreadyConfident() {
        AtomicInteger calls = new AtomicInteger();
        IntentInferenceGateway gateway = gateway(
                enabled(),
                propose(CallIntent.BRANCH_OR_ATM, 0.9, calls)
        );

        assertThat(refine(gateway, CONFIDENT)).isEqualTo(CONFIDENT);
        assertThat(calls).hasValue(0);
    }

    @Test
    void refinesAWeakDetectionWhenTheProposalIsEligible() {
        IntentInferenceGateway gateway = gateway(
                enabled(),
                propose(CallIntent.BRANCH_OR_ATM, 0.9, new AtomicInteger())
        );

        IntentDetection refined = refine(gateway, WEAK);

        assertThat(refined.intent()).isEqualTo(CallIntent.BRANCH_OR_ATM);
        assertThat(refined.rationale()).contains("Model proposal");
    }

    @Test
    void refusesProposalsForPrivilegedIntents() {
        // A model must never be the reason a money-moving or card-blocking workflow is selected.
        for (CallIntent privileged : List.of(
                CallIntent.CARD_BLOCK, CallIntent.BILL_PAYMENT, CallIntent.FRAUD_REPORT)) {
            IntentInferenceGateway gateway = gateway(
                    enabled(),
                    propose(privileged, 0.99, new AtomicInteger())
            );

            assertThat(refine(gateway, WEAK))
                    .as("proposal for %s must be refused", privileged)
                    .isEqualTo(WEAK);
        }
    }

    @Test
    void discardsAnOutOfVocabularyProposal() {
        IntentInferenceGateway gateway = gateway(enabled(), request ->
                Optional.of(new IntentProposal(null, 0.99, "hallucinated")));

        assertThat(refine(gateway, WEAK)).isEqualTo(WEAK);
    }

    @Test
    void clampsReportedConfidenceToTheConfiguredCeiling() {
        AgentProperties properties = enabled();
        IntentInferenceGateway gateway = gateway(
                properties,
                propose(CallIntent.BRANCH_OR_ATM, 0.999, new AtomicInteger())
        );

        IntentDetection refined = refine(gateway, WEAK);

        assertThat(refined.confidence())
                .isLessThanOrEqualTo(properties.getOrchestration().getIntentInference().getMaxProposalConfidence());
    }

    @Test
    void abandonsASlowProviderAndKeepsTheDeterministicAnswer() {
        AgentProperties properties = enabled();
        properties.getOrchestration().getIntentInference().setTimeout(Duration.ofMillis(50));
        IntentInferenceGateway gateway = gateway(properties, request -> {
            try {
                Thread.sleep(2000);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
            return Optional.of(new IntentProposal(CallIntent.BRANCH_OR_ATM, 0.9, "too slow"));
        });

        assertThat(refine(gateway, WEAK)).isEqualTo(WEAK);
    }

    @Test
    void degradesToTheDeterministicAnswerWhenTheProviderThrows() {
        IntentInferenceGateway gateway = gateway(enabled(), request -> {
            throw new IllegalStateException("provider exploded");
        });

        assertThat(refine(gateway, WEAK)).isEqualTo(WEAK);
    }

    @Test
    void truncatesTheUtteranceBeforeItLeavesTheProcess() {
        AgentProperties properties = enabled();
        properties.getOrchestration().getIntentInference().setMaxUtteranceCharacters(20);
        StringBuilder seen = new StringBuilder();
        IntentInferenceGateway gateway = gateway(properties, request -> {
            seen.append(request.redactedUtterance());
            return Optional.empty();
        });

        gateway.refine(WEAK, "x".repeat(500), List.of(), "en-IN");

        assertThat(seen.length()).isEqualTo(20);
    }

    @Test
    void neverSendsPrivilegedIntentsInTheAllowedVocabulary() {
        StringBuilder captured = new StringBuilder();
        IntentInferenceGateway gateway = gateway(enabled(), request -> {
            captured.append(request.allowedIntents());
            return Optional.empty();
        });

        gateway.refine(WEAK, "something unclear", List.of(), "en-IN");

        assertThat(captured.toString())
                .doesNotContain("CARD_BLOCK")
                .doesNotContain("BILL_PAYMENT")
                .doesNotContain("FRAUD_REPORT");
    }

    @Test
    void callsTheProviderAtMostOncePerTurn() {
        AtomicInteger calls = new AtomicInteger();
        IntentInferenceGateway gateway = gateway(
                enabled(),
                propose(CallIntent.BRANCH_OR_ATM, 0.9, calls)
        );

        refine(gateway, WEAK);

        assertThat(calls).hasValue(1);
    }

    private IntentDetection refine(IntentInferenceGateway gateway, IntentDetection deterministic) {
        return gateway.refine(deterministic, "I am not sure what I need", List.of(), "en-IN");
    }

    private AgentProperties enabled() {
        AgentProperties properties = new AgentProperties();
        properties.getOrchestration().getIntentInference().setProvider("fake");
        return properties;
    }

    private IntentInferenceGateway gateway(AgentProperties properties, FakePort port) {
        return new IntentInferenceGateway(port, properties);
    }

    private FakePort propose(CallIntent intent, double confidence, AtomicInteger calls) {
        return request -> {
            calls.incrementAndGet();
            return Optional.of(new IntentProposal(intent, confidence, "fake rationale"));
        };
    }

    @FunctionalInterface
    private interface FakePort extends IntentInferencePort {

        Optional<IntentProposal> infer(IntentInferenceRequest request);

        @Override
        default Optional<IntentProposal> inferIntent(IntentInferenceRequest request) {
            return infer(request);
        }

        @Override
        default String providerName() {
            return "fake";
        }
    }
}
