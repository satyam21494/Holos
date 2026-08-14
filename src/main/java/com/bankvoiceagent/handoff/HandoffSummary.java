package com.bankvoiceagent.handoff;

import com.bankvoiceagent.auth.AuthenticationMethod;
import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.domain.CustomerVerification;
import com.bankvoiceagent.domain.EscalationReason;
import java.time.Instant;
import java.util.List;

/**
 * What the receiving human is told, and nothing more.
 *
 * <p>The point of a handoff summary is that the customer should not have to repeat themselves — but
 * a person picking up a call is not entitled to more than the agent legitimately held. So this
 * carries the <em>state</em> of verification rather than any credential, a masked caller rather than
 * a full number, and transcript lines that have already been through
 * {@link com.bankvoiceagent.service.TranscriptRedactor}. There is no field here that could hold an
 * OTP, PIN, CVV, or full card number.
 *
 * @param sessionId           call session being transferred
 * @param tenantId            owning tenant
 * @param maskedCaller        caller number with all but the last digits masked
 * @param customerReference   opaque internal customer id, or null when never identified
 * @param verification        how far verification actually got
 * @param verifiedMethod      method that succeeded, or null
 * @param verificationAttempts failed attempts so far, so the human knows if the caller was struggling
 * @param detectedIntent      what the agent believed the customer wanted
 * @param escalationReason    why this is being handed over
 * @param workflowProgress    tools that ran and their references, for continuity
 * @param recentTranscript    tail of the already-redacted transcript
 * @param memorySummary       short conversation memory summary
 * @param handedOffAt         when the handoff was raised
 */
public record HandoffSummary(
        String sessionId,
        String tenantId,
        String maskedCaller,
        String customerReference,
        CustomerVerification verification,
        AuthenticationMethod verifiedMethod,
        int verificationAttempts,
        CallIntent detectedIntent,
        EscalationReason escalationReason,
        List<String> workflowProgress,
        List<String> recentTranscript,
        String memorySummary,
        Instant handedOffAt
) {

    public HandoffSummary {
        workflowProgress = workflowProgress == null ? List.of() : List.copyOf(workflowProgress);
        recentTranscript = recentTranscript == null ? List.of() : List.copyOf(recentTranscript);
    }
}
