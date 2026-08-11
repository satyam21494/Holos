package com.bankvoiceagent.domain;

import java.util.List;

public record ConversationMemory(
        String sessionId,
        String customerId,
        CustomerVerification verification,
        CallIntent currentIntent,
        boolean escalationRequired,
        EscalationReason escalationReason,
        String summary,
        List<String> recentTranscript
) {

    public static ConversationMemory from(CallSession session) {
        List<String> transcript = session.getRedactedTranscript();
        int from = Math.max(0, transcript.size() - 8);
        return new ConversationMemory(
                session.getSessionId(),
                session.getCustomerId(),
                session.getVerification(),
                session.getCurrentIntent(),
                session.isEscalationRequired(),
                session.getEscalationReason(),
                session.memorySummary(),
                transcript.subList(from, transcript.size())
        );
    }
}
