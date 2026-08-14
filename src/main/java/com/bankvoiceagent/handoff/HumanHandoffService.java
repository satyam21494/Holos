package com.bankvoiceagent.handoff;

import com.bankvoiceagent.auth.AuthenticationMethod;
import com.bankvoiceagent.auth.AuthenticationStatus;
import com.bankvoiceagent.domain.CallSession;
import com.bankvoiceagent.domain.EscalationReason;
import com.bankvoiceagent.events.DomainEvent;
import com.bankvoiceagent.events.EventPublisher;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Builds the privacy-aware handoff summary and hands the conversation to a person.
 *
 * <p>Two rules shape what goes in the summary. The customer should not have to start over, so
 * verification state, intent, and workflow progress travel with them. But a human picking up a call
 * is not entitled to more than the agent legitimately held, so the caller number is masked, the
 * transcript is the already-redacted one, and no credential or challenge value is carried at all.
 */
@Service
public class HumanHandoffService {

    private static final Logger log = LoggerFactory.getLogger(HumanHandoffService.class);

    /** Enough recent turns for context without shipping the whole call. */
    private static final int TRANSCRIPT_TAIL_LINES = 12;

    private final HumanHandoffPort handoffPort;
    private final EventPublisher eventPublisher;

    public HumanHandoffService(HumanHandoffPort handoffPort, EventPublisher eventPublisher) {
        this.handoffPort = handoffPort;
        this.eventPublisher = eventPublisher;
    }

    public HandoffResult handOff(CallSession session, HandoffChannel channel, String destination) {
        HandoffSummary summary = summarize(session);
        publish("HumanHandoffRequested", summary, null);

        HandoffResult result;
        try {
            result = handoffPort.transfer(new HandoffRequest(channel, destination, summary));
        } catch (RuntimeException exception) {
            // A provider that throws must not take the call down with it.
            log.warn("Human handoff provider {} failed for session {}", handoffPort.providerName(),
                    summary.sessionId());
            result = HandoffResult.rejected("The transfer could not be placed.");
        }

        publish(result.accepted() ? "HumanHandoffCompleted" : "HumanHandoffFailed", summary,
                result.providerReference());
        return result;
    }

    /**
     * Builds the summary without transferring, so callers can inspect exactly what would be shared.
     */
    public HandoffSummary summarize(CallSession session) {
        return new HandoffSummary(
                session.getSessionId(),
                session.getTenantId(),
                maskCaller(session.getCallerPhoneNumber()),
                session.getCustomerId(),
                session.getVerification(),
                verifiedMethod(session),
                session.getVerificationAttempts(),
                session.getCurrentIntent(),
                session.getEscalationReason(),
                workflowProgress(session),
                transcriptTail(session),
                session.memorySummary(),
                Instant.now()
        );
    }

    /**
     * Keeps only the last few digits. A human agent needs enough to confirm they have the right
     * call, not the customer's full number.
     */
    private String maskCaller(String callerPhoneNumber) {
        if (callerPhoneNumber == null || callerPhoneNumber.isBlank()) {
            return "unknown";
        }
        String digits = callerPhoneNumber.replaceAll("\\D", "");
        if (digits.length() <= 4) {
            return "****";
        }
        return "*".repeat(digits.length() - 4) + digits.substring(digits.length() - 4);
    }

    /** Only report a method once verification actually succeeded. */
    private AuthenticationMethod verifiedMethod(CallSession session) {
        return session.getAuthenticationStatus() == AuthenticationStatus.VERIFIED
                ? session.getRequiredAuthenticationMethod()
                : null;
    }

    private List<String> workflowProgress(CallSession session) {
        List<String> progress = new ArrayList<>();
        if (session.getLastToolName() != null) {
            String reference = session.getLastToolReference();
            progress.add(reference == null || reference.isBlank()
                    ? session.getLastToolName()
                    : session.getLastToolName() + " (" + reference + ")");
        }
        if (session.getPendingConfirmationIntent() != null) {
            progress.add("awaiting customer confirmation for " + session.getPendingConfirmationIntent());
        }
        return progress;
    }

    private List<String> transcriptTail(CallSession session) {
        List<String> transcript = session.getRedactedTranscript();
        if (transcript.size() <= TRANSCRIPT_TAIL_LINES) {
            return transcript;
        }
        return List.copyOf(transcript.subList(transcript.size() - TRANSCRIPT_TAIL_LINES, transcript.size()));
    }

    private void publish(String type, HandoffSummary summary, String providerReference) {
        Map<String, String> payload = new HashMap<>();
        payload.put("sessionId", summary.sessionId());
        payload.put("verification", String.valueOf(summary.verification()));
        payload.put("intent", String.valueOf(summary.detectedIntent()));
        payload.put("reason", String.valueOf(
                summary.escalationReason() == null ? EscalationReason.CUSTOMER_REQUESTED_AGENT : summary.escalationReason()));
        payload.put("provider", handoffPort.providerName());
        if (providerReference != null) {
            payload.put("providerReference", providerReference);
        }
        // The transcript deliberately does not go into the event payload: audit events fan out to
        // Kafka and other consumers with different retention than the session store.
        eventPublisher.publish(DomainEvent.forTenant(
                type,
                summary.sessionId(),
                summary.tenantId(),
                Map.copyOf(payload)
        ));
    }
}
