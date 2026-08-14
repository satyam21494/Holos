package com.bankvoiceagent.tools;

/**
 * Customer authentication a tool requires before it may run. Enforced by deterministic code, never
 * by the model: an LLM may propose a tool, but the runtime decides whether the caller has cleared
 * this bar.
 */
public enum ToolAuthLevel {
    /** No customer identification needed (hours, locations, public policy answers). */
    NONE,
    /** Caller identified but not strongly verified (self-declared reference numbers). */
    IDENTIFIED,
    /** Customer verified through the step-up authentication flow. */
    VERIFIED,
    /** Verified plus a fresh step-up (OTP or biometric) for the specific action. */
    STEP_UP
}
