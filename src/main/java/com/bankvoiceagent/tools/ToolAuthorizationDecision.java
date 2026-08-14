package com.bankvoiceagent.tools;

public record ToolAuthorizationDecision(
        boolean allowed,
        boolean confirmationRequired,
        String denialReason
) {

    public static ToolAuthorizationDecision allow() {
        return new ToolAuthorizationDecision(true, false, null);
    }

    public static ToolAuthorizationDecision allowAfterConfirmation() {
        return new ToolAuthorizationDecision(true, true, null);
    }

    public static ToolAuthorizationDecision deny(String reason) {
        return new ToolAuthorizationDecision(false, false, reason);
    }
}
