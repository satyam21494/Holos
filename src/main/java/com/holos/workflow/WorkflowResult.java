package com.holos.workflow;

import java.util.List;
import java.util.Map;

/**
 * Outcome of one lifecycle run.
 *
 * @param status         where the workflow ended up
 * @param phaseReached   last phase entered, for diagnosis and audit
 * @param spokenMessage  already-redacted text safe to speak to the customer
 * @param missingSlots   what still needs collecting when status is NEEDS_INPUT
 * @param reference      external reference produced by the action, when there is one
 * @param safePayload    small, redacted values for the audit record and operator UI
 */
public record WorkflowResult(
        WorkflowStatus status,
        WorkflowPhase phaseReached,
        String spokenMessage,
        List<String> missingSlots,
        String reference,
        Map<String, String> safePayload
) {

    public WorkflowResult {
        missingSlots = missingSlots == null ? List.of() : List.copyOf(missingSlots);
        safePayload = safePayload == null ? Map.of() : Map.copyOf(safePayload);
    }

    public static WorkflowResult needsInput(String message, List<String> missingSlots) {
        return new WorkflowResult(
                WorkflowStatus.NEEDS_INPUT, WorkflowPhase.INTAKE, message, missingSlots, null, Map.of());
    }

    public static WorkflowResult needsVerification(String message) {
        return new WorkflowResult(
                WorkflowStatus.NEEDS_VERIFICATION, WorkflowPhase.IDENTITY, message, List.of(), null, Map.of());
    }

    public static WorkflowResult needsConfirmation(String message) {
        return new WorkflowResult(
                WorkflowStatus.NEEDS_CONFIRMATION, WorkflowPhase.CONFIRMATION, message, List.of(), null, Map.of());
    }

    public static WorkflowResult rejected(String message) {
        return new WorkflowResult(
                WorkflowStatus.REJECTED, WorkflowPhase.VALIDATION, message, List.of(), null, Map.of());
    }

    public static WorkflowResult completed(String message, String reference, Map<String, String> safePayload) {
        return new WorkflowResult(
                WorkflowStatus.COMPLETED, WorkflowPhase.RESULT, message, List.of(), reference, safePayload);
    }

    public static WorkflowResult handedOff(String message, WorkflowPhase phaseReached) {
        return new WorkflowResult(
                WorkflowStatus.HANDED_OFF, phaseReached, message, List.of(), null, Map.of());
    }

    /** The same outcome with a different thing said to the caller. Status, phase, slots, reference and
     * safe payload are untouched, so routing and audit never depend on the wording. */
    public WorkflowResult withSpokenMessage(String message) {
        return new WorkflowResult(status, phaseReached, message, missingSlots, reference, safePayload);
    }
}
