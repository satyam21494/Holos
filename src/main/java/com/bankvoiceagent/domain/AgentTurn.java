package com.bankvoiceagent.domain;

public record AgentTurn(
        String text,
        CallIntent intent,
        boolean escalationRequired,
        EscalationReason escalationReason,
        String toolName,
        String toolReference,
        String memorySummary
) {

    public AgentTurn(
            String text,
            CallIntent intent,
            boolean escalationRequired,
            EscalationReason escalationReason
    ) {
        this(text, intent, escalationRequired, escalationReason, null, null, null);
    }
}
