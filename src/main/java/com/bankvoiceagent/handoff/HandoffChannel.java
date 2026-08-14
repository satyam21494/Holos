package com.bankvoiceagent.handoff;

/**
 * How the customer reaches a person. Kept provider-neutral so the runtime does not care whether a
 * tenant runs PSTN transfer, a SIP refer, or a CCaaS queue.
 */
public enum HandoffChannel {
    /** Warm or blind transfer over the public telephone network. */
    PSTN,
    /** SIP REFER to another endpoint. */
    SIP,
    /** Hand into a contact-centre platform queue (Genesys, NICE, Amazon Connect, and similar). */
    CCAAS,
    /** No live agent available; create a work item for follow-up instead. */
    CALLBACK_QUEUE
}
