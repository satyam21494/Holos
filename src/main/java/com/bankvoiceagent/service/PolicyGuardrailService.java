package com.bankvoiceagent.service;

import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.domain.CallSession;
import com.bankvoiceagent.domain.CustomerVerification;
import com.bankvoiceagent.domain.EscalationReason;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class PolicyGuardrailService {

    public EscalationReason escalationReason(CallSession session, CallIntent intent, String utterance) {
        return escalationReason(session, new IntentDetection(intent, 1.0, "Caller supplied intent"), utterance);
    }

    public EscalationReason escalationReason(CallSession session, IntentDetection detection, String utterance) {
        String text = utterance == null ? "" : utterance.toLowerCase(Locale.ROOT);
        CallIntent intent = detection.intent();

        if (intent == CallIntent.HUMAN_ESCALATION) {
            return EscalationReason.CUSTOMER_REQUESTED_AGENT;
        }
        if (intent == CallIntent.FRAUD_REPORT) {
            return EscalationReason.FRAUD_OR_DISPUTE;
        }
        if (text.contains("wire transfer")
                || text.contains("change phone")
                || text.contains("change email")
                || text.contains("close account")) {
            return EscalationReason.HIGH_RISK_FINANCIAL_ACTION;
        }
        if (session.getVerification() == CustomerVerification.FAILED && session.getVerificationAttempts() >= 2) {
            return EscalationReason.VERIFICATION_FAILED;
        }
        if (detection.confidence() < 0.4) {
            return EscalationReason.LOW_CONFIDENCE;
        }

        return null;
    }

    public boolean requiresVerifiedCustomer(CallIntent intent) {
        return intent == CallIntent.BALANCE_INQUIRY
                || intent == CallIntent.CARD_BLOCK
                || intent == CallIntent.LOAN_STATUS
                || intent == CallIntent.BILL_PAYMENT;
    }
}
