package com.bankvoiceagent.domain;

public enum EscalationReason {
    CUSTOMER_REQUESTED_AGENT,
    HIGH_RISK_FINANCIAL_ACTION,
    VERIFICATION_FAILED,
    FRAUD_OR_DISPUTE,
    POLICY_BLOCKED,
    LOW_CONFIDENCE,
    SAFETY_HAZARD
}
