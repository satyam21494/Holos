package com.bankvoiceagent.workflow;

import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.industry.IndustryType;
import com.bankvoiceagent.tools.ToolAuthLevel;
import java.util.List;
import java.util.Optional;

/**
 * A workflow supplies the steps; {@link WorkflowExecutor} supplies the sequencing.
 *
 * <p>Splitting it this way is the point of the abstraction. An author cannot forget to check
 * identity before lookup, or to ask for confirmation before acting, because they never get to write
 * that ordering. Adding a vertical means implementing these methods, not re-deriving the safety
 * rules each time.
 */
public interface LifecycleWorkflow {

    String workflowKey();

    IndustryType industry();

    /**
     * Spoken intent this workflow answers, when it is reachable by voice. Declared here rather than
     * in a central table so the mapping lives beside the workflow it belongs to, and a workflow that
     * is not yet safe to reach by speech simply omits it.
     */
    default Optional<CallIntent> servesIntent() {
        return Optional.empty();
    }

    /** Slot names that must be collected before the workflow can run. */
    List<String> requiredSlots();

    /** Authentication the customer must have cleared before lookup or action. */
    ToolAuthLevel requiredAuthLevel();

    /** True when the customer must explicitly agree before {@link #act} runs. */
    boolean requiresConfirmation();

    /**
     * Business-rule checks on collected slots. Returns human-readable reasons the request cannot
     * proceed; an empty list means valid. Runs before any external system is touched.
     */
    default List<String> validate(WorkflowContext context) {
        return List.of();
    }

    /**
     * Reads current state. Returning a message here ends the run as COMPLETED without acting, which
     * is how read-only workflows (a bill balance, an outage status) finish.
     */
    default Optional<WorkflowResult> lookup(WorkflowContext context) {
        return Optional.empty();
    }

    /** Performs the change. Only reached once identity, validation, and confirmation have passed. */
    WorkflowResult act(WorkflowContext context);

    /**
     * Reads a slot value from the caller's raw words, for slots whose value the transcript redactor
     * would otherwise remove.
     *
     * <p>This exists because redaction and data capture genuinely conflict: a meter reading is five
     * to eight digits, which is exactly the shape the redactor treats as a sensitive identifier. The
     * transcript still stores the redacted form — only the slot sees the raw text, and only through
     * this method.
     *
     * <p>Implementations must return a <em>bounded</em> value they positively recognise, never the
     * whole utterance, so a card number or an OTP spoken by mistake cannot be captured as a slot.
     * Returning empty falls back to the redacted text.
     *
     * <p>{@code tenantId} is passed because the bound itself is tenant policy — an industrial network
     * reads longer meters than a domestic one — and the bound is the safety property.
     */
    default Optional<String> extractSlotValue(String slotName, String rawUtterance, String tenantId) {
        return Optional.empty();
    }

    /** Spoken prompt asking for a missing slot. */
    String promptForSlot(String slotName);

    /** Spoken prompt asking the customer to confirm the action. */
    default String confirmationPrompt(WorkflowContext context) {
        return "Just to confirm: should I go ahead?";
    }
}
