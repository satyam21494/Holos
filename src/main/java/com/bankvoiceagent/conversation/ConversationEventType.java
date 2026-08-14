package com.bankvoiceagent.conversation;

/**
 * Provider-neutral conversation event vocabulary.
 *
 * <p>Every telephony and realtime provider reports its own event names and shapes. Normalising to
 * this vocabulary at the adapter edge means the runtime, the audit trail, and any replay or
 * evaluation tooling see one consistent stream regardless of whether a call arrived over Twilio,
 * Exotel, OpenAI Realtime, SIP, or the browser demo.
 */
public enum ConversationEventType {
    CALL_INITIATED,
    CALL_CONNECTED,
    MEDIA_RECEIVED,
    TRANSCRIPT_PARTIAL,
    TRANSCRIPT_FINAL,
    INTERRUPTION_DETECTED,
    TURN_COMMITTED,
    TOOL_PROPOSED,
    TOOL_APPROVED,
    TOOL_DENIED,
    TOOL_STARTED,
    TOOL_COMPLETED,
    TOOL_FAILED,
    RESPONSE_STARTED,
    RESPONSE_COMPLETED,
    RESPONSE_CANCELLED,
    TRANSFER_REQUESTED,
    TRANSFER_COMPLETED,
    TRANSFER_FAILED,
    CONSENT_CAPTURED,
    CALL_ENDED,
    POST_CALL_ANALYSIS_COMPLETED
}
