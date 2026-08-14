package com.bankvoiceagent.service;

import java.util.Map;

public record ToolCallResult(
        String toolName,
        boolean executed,
        boolean success,
        String referenceId,
        String userMessage,
        Map<String, Object> safePayload
) {

    public boolean isConfirmationRequired() {
        return "true".equals(safePayload.get("confirmationRequired"));
    }

    public static ToolCallResult notExecuted(String message) {
        return new ToolCallResult(null, false, false, null, message, Map.of());
    }

    /**
     * The tool is authorized but the customer has not yet confirmed a consequential action. The
     * runtime must speak the prompt and wait; it must not execute on this turn.
     */
    public static ToolCallResult confirmationRequired(String toolName, String prompt) {
        return new ToolCallResult(
                toolName,
                false,
                false,
                null,
                prompt,
                Map.of("confirmationRequired", "true")
        );
    }
}
