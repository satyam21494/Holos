package com.bankvoiceagent.tools;

/**
 * Highest sensitivity of data a tool may touch. Used to decide redaction, retention, and whether
 * results may be echoed into a model prompt.
 */
public enum ToolPiiClass {
    NONE,
    CONTACT,
    FINANCIAL,
    HEALTH,
    BIOMETRIC
}
