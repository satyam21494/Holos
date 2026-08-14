package com.bankvoiceagent.workflow;

public enum WorkflowStatus {
    /** Needs more information from the customer before it can proceed. */
    NEEDS_INPUT,
    /** Blocked until the customer verifies to the required level. */
    NEEDS_VERIFICATION,
    /** Waiting on explicit customer agreement before acting. */
    NEEDS_CONFIRMATION,
    /** Finished successfully. */
    COMPLETED,
    /** Could not proceed and was handed to a person. */
    HANDED_OFF,
    /** Rejected on validation grounds; the customer is told what was wrong. */
    REJECTED
}
