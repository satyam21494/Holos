package com.bankvoiceagent.workflow;

/**
 * The shared lifecycle every industry workflow runs through, in order.
 *
 * <p>The order is the safety property. Identity is proven before anything is looked up; a customer
 * confirms before anything changes; the audit record is written from the executor rather than left
 * to each workflow to remember. A workflow author supplies the steps, not the sequencing, so a new
 * vertical cannot accidentally act before it verifies.
 */
public enum WorkflowPhase {
    /** Collect what the workflow needs from the conversation. */
    INTAKE,
    /** Prove who the customer is, to the level this workflow requires. */
    IDENTITY,
    /** Check the collected values make sense before touching an external system. */
    VALIDATION,
    /** Read current state from the business system. */
    LOOKUP,
    /** Get explicit agreement for anything consequential. */
    CONFIRMATION,
    /** Perform the change. */
    ACTION,
    /** Compose what the customer is told. */
    RESULT,
    /** Emit the durable audit record. */
    AUDIT,
    /** Hand to a person, when policy or failure requires it. */
    HANDOFF
}
