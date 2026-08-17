package com.holos.orchestration;

import com.holos.domain.CallIntent;
import com.holos.domain.EscalationReason;
import com.holos.domain.SentimentSignal;
import com.holos.service.SafetyHazardMatch;

/**
 * The single typed outcome of reading one customer turn, produced before anything is executed.
 *
 * <p>Everything the runtime needs to act is decided here by deterministic code: what the customer
 * wants, how confident we are, what language they used, how they sound, how much is at stake,
 * whether they must be verified first, which tool is a candidate, and whether the turn should go
 * to a human instead. A model may later be consulted to fill in {@code intent} when deterministic
 * matching is weak, but it never decides authorization, escalation, or execution.
 *
 * @param intent               classified intent for this turn
 * @param confidence           0.0–1.0 confidence in {@code intent}
 * @param language             BCP-47-style tag detected for the utterance
 * @param sentiment            coarse emotional read, used to bias toward a human
 * @param risk                 how consequential this turn is
 * @param verificationRequired whether the customer must be verified before the workflow may run
 * @param toolCandidate        registered tool that would fulfil the intent, or null
 * @param escalationReason     non-null when the turn must go to a human instead of executing
 * @param safetyHazard         non-null when a life- or property-safety report short-circuits everything
 * @param rationale            short human-readable explanation for operators and evaluation traces
 */
public record OrchestrationDecision(
        CallIntent intent,
        double confidence,
        String language,
        SentimentSignal sentiment,
        ConversationRisk risk,
        boolean verificationRequired,
        String toolCandidate,
        EscalationReason escalationReason,
        SafetyHazardMatch safetyHazard,
        String rationale
) {

    public boolean isSafetyHazard() {
        return safetyHazard != null;
    }

    public boolean isEscalation() {
        return escalationReason != null;
    }
}
