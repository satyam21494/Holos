package com.bankvoiceagent.tools;

public enum ToolIdempotency {
    /** Safe to repeat; no state change (lookups). */
    READ_ONLY,
    /** Repeats are deduplicated by an idempotency key supplied by the runtime. */
    IDEMPOTENT_KEYED,
    /** Repeating causes a second real-world effect. Requires confirmation and careful retry policy. */
    NON_IDEMPOTENT
}
