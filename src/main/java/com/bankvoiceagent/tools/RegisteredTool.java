package com.bankvoiceagent.tools;

import com.bankvoiceagent.industry.IndustryType;
import java.time.Duration;
import java.util.Set;

/**
 * Declaration of a tool the orchestrator is allowed to invoke. Everything the runtime needs to
 * authorize, rate-limit, audit, and safely retry a tool call is declared here rather than inferred
 * at call time.
 *
 * @param name              stable tool name referenced by the orchestrator and audit trail
 * @param description       short human description; safe for operator UIs
 * @param industries        industries this tool is offered to; empty means every industry
 * @param workflowKey       industry workflow key this tool fulfils, if any
 * @param authLevel         customer authentication required before execution
 * @param piiClass          highest sensitivity of data the tool touches
 * @param idempotency       repeat-safety, which drives retry and confirmation behavior
 * @param confirmationRequired whether the customer must explicitly confirm before execution
 * @param timeout           per-call timeout budget
 * @param maxAttempts       total attempts including the first, for retryable failures only
 * @param auditEventType    outbox event type emitted on completion
 * @param handoffOnFailure  whether a failure should route the conversation to a human
 */
public record RegisteredTool(
        String name,
        String description,
        Set<IndustryType> industries,
        String workflowKey,
        ToolAuthLevel authLevel,
        ToolPiiClass piiClass,
        ToolIdempotency idempotency,
        boolean confirmationRequired,
        Duration timeout,
        int maxAttempts,
        String auditEventType,
        boolean handoffOnFailure
) {

    public RegisteredTool {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Tool name is required.");
        }
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be at least 1 for tool " + name);
        }
        if (idempotency == ToolIdempotency.NON_IDEMPOTENT && maxAttempts > 1) {
            throw new IllegalArgumentException(
                    "Non-idempotent tool " + name + " must not be configured to retry automatically."
            );
        }
        if (idempotency != ToolIdempotency.READ_ONLY
                && authLevel == ToolAuthLevel.NONE) {
            throw new IllegalArgumentException(
                    "State-changing tool " + name + " must require customer authentication."
            );
        }
        industries = industries == null ? Set.of() : Set.copyOf(industries);
    }

    public boolean availableTo(IndustryType industry) {
        return industries.isEmpty() || industries.contains(industry);
    }
}
