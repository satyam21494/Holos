package com.bankvoiceagent.orchestration;

import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.domain.CallSession;
import com.bankvoiceagent.domain.CustomerVerification;
import com.bankvoiceagent.domain.EscalationReason;
import com.bankvoiceagent.service.IntentClassifier;
import com.bankvoiceagent.service.IntentDetection;
import com.bankvoiceagent.service.PolicyGuardrailService;
import com.bankvoiceagent.service.SafetyHazardDetector;
import com.bankvoiceagent.orchestration.inference.IntentInferenceGateway;
import com.bankvoiceagent.service.SafetyHazardMatch;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Turns one customer utterance into a single typed {@link OrchestrationDecision}.
 *
 * <p>Ordering is deliberate and is the safety contract of the runtime:
 * <ol>
 *   <li>Safety hazards short-circuit everything, before intent is even considered.</li>
 *   <li>Deterministic intent classification runs next. A schema-constrained model may then be
 *       consulted through {@link com.bankvoiceagent.orchestration.inference.IntentInferenceGateway},
 *       but only when keyword matching is weak, and it can never introduce a privileged intent.</li>
 *   <li>Policy decides escalation.</li>
 *   <li>Sentiment can raise escalation but can never lower it.</li>
 * </ol>
 *
 * <p>This class decides; it does not act. Execution, persistence, and speaking are the caller's job,
 * which keeps the decision independently testable.
 */
@Service
public class OrchestrationPipeline {

    private final SafetyHazardDetector safetyHazardDetector;
    private final IntentClassifier intentClassifier;
    private final PolicyGuardrailService policyGuardrailService;
    private final LanguageDetector languageDetector;
    private final SentimentAnalyzer sentimentAnalyzer;
    private final IntentInferenceGateway intentInferenceGateway;

    public OrchestrationPipeline(
            SafetyHazardDetector safetyHazardDetector,
            IntentClassifier intentClassifier,
            PolicyGuardrailService policyGuardrailService,
            LanguageDetector languageDetector,
            SentimentAnalyzer sentimentAnalyzer,
            IntentInferenceGateway intentInferenceGateway
    ) {
        this.safetyHazardDetector = safetyHazardDetector;
        this.intentClassifier = intentClassifier;
        this.policyGuardrailService = policyGuardrailService;
        this.languageDetector = languageDetector;
        this.sentimentAnalyzer = sentimentAnalyzer;
        this.intentInferenceGateway = intentInferenceGateway;
    }

    public OrchestrationDecision decide(
            CallSession session,
            String redactedUtterance,
            String tenantDefaultLanguage
    ) {
        String language = languageDetector.detect(redactedUtterance, tenantDefaultLanguage);
        SentimentSignal sentiment = sentimentAnalyzer.analyze(redactedUtterance);

        Optional<SafetyHazardMatch> hazard = safetyHazardDetector.detect(redactedUtterance);
        if (hazard.isPresent()) {
            return new OrchestrationDecision(
                    CallIntent.HUMAN_ESCALATION,
                    1.0,
                    language,
                    sentiment,
                    ConversationRisk.HIGH,
                    false,
                    null,
                    EscalationReason.SAFETY_HAZARD,
                    hazard.get(),
                    "Safety hazard reported: " + hazard.get().category()
            );
        }

        // Deterministic first, always. The gateway consults a model only when this is genuinely
        // weak, and can never introduce a privileged intent or outrank a confident keyword match.
        IntentDetection detection = intentInferenceGateway.refine(
                intentClassifier.detect(redactedUtterance),
                redactedUtterance,
                session.getCurrentIntent() == null ? List.of() : List.of(session.getCurrentIntent()),
                language
        );
        CallIntent intent = detection.intent();
        boolean verificationRequired = policyGuardrailService.requiresVerifiedCustomer(intent);
        String toolCandidate = toolCandidateFor(intent);

        EscalationReason escalationReason = policyGuardrailService.escalationReason(
                session,
                detection,
                redactedUtterance
        );
        String rationale = detection.rationale();

        // Sentiment may add an escalation but must never clear one policy already raised.
        if (escalationReason == null && sentiment == SentimentSignal.DISTRESSED) {
            escalationReason = EscalationReason.CUSTOMER_REQUESTED_AGENT;
            rationale = "Customer sounds distressed; routing to a person.";
        }

        return new OrchestrationDecision(
                intent,
                detection.confidence(),
                language,
                sentiment,
                riskFor(intent, session, sentiment),
                verificationRequired,
                toolCandidate,
                escalationReason,
                null,
                rationale
        );
    }

    private ConversationRisk riskFor(CallIntent intent, CallSession session, SentimentSignal sentiment) {
        if (intent == CallIntent.CARD_BLOCK
                || intent == CallIntent.BILL_PAYMENT
                || intent == CallIntent.FRAUD_REPORT) {
            return ConversationRisk.HIGH;
        }
        if (session.getVerification() == CustomerVerification.FAILED) {
            return ConversationRisk.HIGH;
        }
        if (intent == CallIntent.BALANCE_INQUIRY
                || intent == CallIntent.LOAN_STATUS
                || sentiment != SentimentSignal.NEUTRAL) {
            return ConversationRisk.ELEVATED;
        }
        return ConversationRisk.LOW;
    }

    private String toolCandidateFor(CallIntent intent) {
        return switch (intent) {
            case CARD_BLOCK -> "block_card";
            case BALANCE_INQUIRY -> "balance_inquiry";
            case LOAN_STATUS -> "loan_emi_inquiry";
            case BILL_PAYMENT -> "bill_payment";
            default -> null;
        };
    }
}
