package com.bankvoiceagent.industry.utilities.oracle;

/**
 * A write to Oracle failed. Deliberately unchecked and surfaced rather than swallowed: the
 * {@code WorkflowExecutor} turns it into a handoff, which is the right outcome — silently losing a
 * submitted meter reading is worse than telling the customer it did not go through.
 */
public class OracleCcsException extends RuntimeException {

    public OracleCcsException(String message) {
        super(message);
    }
}
