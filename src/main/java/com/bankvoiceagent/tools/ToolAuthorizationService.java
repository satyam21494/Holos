package com.bankvoiceagent.tools;

import com.bankvoiceagent.domain.CallSession;
import com.bankvoiceagent.domain.CustomerVerification;
import com.bankvoiceagent.industry.IndustryType;
import org.springframework.stereotype.Service;

/**
 * The single deterministic gate between a proposed tool call and its execution.
 *
 * <p>Model output is untrusted: it may only name a tool. This service decides whether that tool
 * exists, is offered to the tenant's industry, has cleared the customer authentication bar, and
 * whether the customer must confirm first. Nothing else in the runtime may execute a registered
 * tool without passing through here.
 */
@Service
public class ToolAuthorizationService {

    private final ToolRegistry toolRegistry;

    public ToolAuthorizationService(ToolRegistry toolRegistry) {
        this.toolRegistry = toolRegistry;
    }

    public ToolAuthorizationDecision authorize(
            String proposedToolName,
            CallSession session,
            IndustryType industry,
            boolean customerConfirmed
    ) {
        RegisteredTool tool = toolRegistry.find(proposedToolName).orElse(null);
        if (tool == null) {
            return ToolAuthorizationDecision.deny("Tool is not registered: " + proposedToolName);
        }
        if (!tool.availableTo(industry)) {
            return ToolAuthorizationDecision.deny(
                    "Tool " + tool.name() + " is not offered for " + industry.slug() + "."
            );
        }
        if (!meetsAuthLevel(tool.authLevel(), session)) {
            return ToolAuthorizationDecision.deny(
                    "Tool " + tool.name() + " requires " + tool.authLevel() + " authentication."
            );
        }
        if (tool.confirmationRequired() && !customerConfirmed) {
            return ToolAuthorizationDecision.allowAfterConfirmation();
        }
        return ToolAuthorizationDecision.allow();
    }

    private boolean meetsAuthLevel(ToolAuthLevel required, CallSession session) {
        return switch (required) {
            case NONE -> true;
            case IDENTIFIED -> session.getCustomerId() != null && !session.getCustomerId().isBlank();
            case VERIFIED, STEP_UP -> session.getVerification() == CustomerVerification.VERIFIED
                    && session.getAuthenticationSessionId() != null
                    && !session.getAuthenticationSessionId().isBlank();
        };
    }
}
