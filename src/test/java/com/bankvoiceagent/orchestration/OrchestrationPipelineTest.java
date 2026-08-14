package com.bankvoiceagent.orchestration;

import static org.assertj.core.api.Assertions.assertThat;

import com.bankvoiceagent.config.AgentProperties;
import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.domain.CallSession;
import com.bankvoiceagent.domain.EscalationReason;
import com.bankvoiceagent.orchestration.inference.DisabledIntentInferencePort;
import com.bankvoiceagent.orchestration.inference.IntentInferenceGateway;
import com.bankvoiceagent.service.IntentClassifier;
import com.bankvoiceagent.service.PolicyGuardrailService;
import com.bankvoiceagent.service.SafetyHazardCategory;
import com.bankvoiceagent.service.SafetyHazardDetector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OrchestrationPipelineTest {

    private OrchestrationPipeline pipeline;

    @BeforeEach
    void setUp() {
        pipeline = new OrchestrationPipeline(
                new SafetyHazardDetector(),
                new IntentClassifier(),
                new PolicyGuardrailService(),
                new LanguageDetector(),
                new SentimentAnalyzer(),
                new IntentInferenceGateway(
                        new DisabledIntentInferencePort(),
                        new AgentProperties()
                )
        );
    }

    @Test
    void safetyHazardShortCircuitsAheadOfIntentClassification() {
        OrchestrationDecision decision = decide("I smell gas in the kitchen and I want my balance");

        assertThat(decision.isSafetyHazard()).isTrue();
        assertThat(decision.safetyHazard().category()).isEqualTo(SafetyHazardCategory.GAS_LEAK);
        assertThat(decision.escalationReason()).isEqualTo(EscalationReason.SAFETY_HAZARD);
        assertThat(decision.risk()).isEqualTo(ConversationRisk.HIGH);
        // The balance request must not survive as a routable intent.
        assertThat(decision.intent()).isEqualTo(CallIntent.HUMAN_ESCALATION);
        assertThat(decision.toolCandidate()).isNull();
    }

    @Test
    void namesTheToolCandidateAndVerificationRequirementForAWorkflowIntent() {
        OrchestrationDecision decision = decide("What is my balance?");

        assertThat(decision.intent()).isEqualTo(CallIntent.BALANCE_INQUIRY);
        assertThat(decision.toolCandidate()).isEqualTo("balance_inquiry");
        assertThat(decision.verificationRequired()).isTrue();
        assertThat(decision.risk()).isEqualTo(ConversationRisk.ELEVATED);
    }

    @Test
    void billPaymentIsHighRiskAndRequiresVerification() {
        OrchestrationDecision decision = decide("I want to pay my electricity bill");

        assertThat(decision.intent()).isEqualTo(CallIntent.BILL_PAYMENT);
        assertThat(decision.toolCandidate()).isEqualTo("bill_payment");
        assertThat(decision.verificationRequired()).isTrue();
        assertThat(decision.risk()).isEqualTo(ConversationRisk.HIGH);
    }

    @Test
    void distressRoutesToAPersonEvenWhenPolicyWouldNotEscalate() {
        OrchestrationDecision decision = decide("please help me, I am scared about my account");

        assertThat(decision.sentiment()).isEqualTo(SentimentSignal.DISTRESSED);
        assertThat(decision.isEscalation()).isTrue();
        assertThat(decision.rationale()).contains("distressed");
    }

    @Test
    void frustrationIsRecordedAndRaisesRiskWithoutForcingEscalation() {
        OrchestrationDecision decision = decide("this is the third time I am calling about my statement");

        assertThat(decision.sentiment()).isEqualTo(SentimentSignal.FRUSTRATED);
        assertThat(decision.risk()).isNotEqualTo(ConversationRisk.LOW);
    }

    @Test
    void sentimentNeverClearsAnEscalationPolicyAlreadyRaised() {
        // Fraud escalates on policy grounds; a neutral tone must not downgrade that.
        OrchestrationDecision decision = decide("there is fraud on my account");

        assertThat(decision.sentiment()).isEqualTo(SentimentSignal.NEUTRAL);
        assertThat(decision.escalationReason()).isEqualTo(EscalationReason.FRAUD_OR_DISPUTE);
        assertThat(decision.risk()).isEqualTo(ConversationRisk.HIGH);
    }

    @Test
    void detectsScriptBasedLanguageAndFallsBackToTheTenantDefault() {
        assertThat(pipeline.decide(session(), "मेरा बैलेंस क्या है", "en-IN").language()).isEqualTo("hi-IN");
        assertThat(pipeline.decide(session(), "What is my balance?", "en-GB").language()).isEqualTo("en-GB");
        assertThat(pipeline.decide(session(), "What is my balance?", null).language())
                .isEqualTo(LanguageDetector.DEFAULT_LANGUAGE);
    }

    private OrchestrationDecision decide(String utterance) {
        return pipeline.decide(session(), utterance, null);
    }

    private CallSession session() {
        return new CallSession("call-1", "+15551234567", "acme-bank");
    }
}
