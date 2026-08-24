package com.holos.monitoring;

import com.holos.domain.CallFlagReason;
import com.holos.domain.CallIntent;
import com.holos.domain.CallSession;
import com.holos.domain.CustomerVerification;
import com.holos.domain.EscalationReason;
import com.holos.domain.SentimentSignal;
import java.time.Instant;
import java.util.List;

/**
 * The read model live call monitoring's checklist line asked for: transcript and sentiment for one
 * in-progress call, plus enough surrounding state (intent, escalation, verification, and now the
 * auto-action flag) for a supervisor watching it to make sense of all of it. Built straight from
 * the live in-memory {@code CallSession} — deliberately not from {@code CallSessionSnapshot}, which
 * excludes the transcript by design and is a completed-or-active summary row, not a single call's
 * live detail.
 */
public record LiveCallView(
        String sessionId,
        String tenantId,
        CallIntent currentIntent,
        SentimentSignal sentiment,
        boolean escalationRequired,
        EscalationReason escalationReason,
        boolean flaggedForReview,
        CallFlagReason flagReason,
        CustomerVerification verification,
        List<String> transcript,
        Instant startedAt,
        double confidence,
        OperatorState operatorState,
        boolean takeoverRequested,
        String operatorUser,
        List<LiveToolCall> toolCalls
) {

    public static LiveCallView from(CallSession session) {
        return new LiveCallView(
                session.getSessionId(),
                session.getTenantId(),
                session.getCurrentIntent(),
                session.getSentiment(),
                session.isEscalationRequired(),
                session.getEscalationReason(),
                session.isFlaggedForReview(),
                session.getFlagReason(),
                session.getVerification(),
                session.getRedactedTranscript(),
                session.getStartedAt(),
                session.getConfidence(),
                session.getOperatorState(),
                session.isTakeoverRequested(),
                session.getOperatorUser(),
                session.getToolCalls()
        );
    }
}
