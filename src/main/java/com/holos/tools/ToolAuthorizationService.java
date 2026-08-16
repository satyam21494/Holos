package com.holos.tools;

import com.holos.domain.CallSession;
import com.holos.domain.CustomerVerification;
import com.holos.industry.IndustryType;
import com.holos.tools.custom.CustomToolDefinition;
import com.holos.tools.custom.CustomToolDefinitionService;
import org.springframework.stereotype.Service;

/**
 * The single deterministic gate between a proposed tool call and its execution.
 *
 * <p>Model output is untrusted: it may only name a tool. This service decides whether that tool
 * exists, is offered to the tenant's industry, has cleared the customer authentication bar, and
 * whether the customer must confirm first. Nothing else in the runtime may execute a registered
 * tool without passing through here.
 *
 * <p>"Exists" now means two things: a built-in tool from the global {@link ToolRegistry}, or one of
 * the calling tenant's own custom webhook tools. The built-in registry is always checked first, so a
 * tenant can never shadow a platform tool by declaring a custom one under the same name (also
 * enforced at registration in {@link CustomToolDefinitionService}). Everything past that lookup —
 * the actual allow/deny/confirm rules — is unchanged by that addition; only what counts as a
 * "registered tool" got broader.
 */
@Service
public class ToolAuthorizationService {

    private final ToolRegistry toolRegistry;
    private final CustomToolDefinitionService customToolDefinitionService;

    public ToolAuthorizationService(
            ToolRegistry toolRegistry,
            CustomToolDefinitionService customToolDefinitionService
    ) {
        this.toolRegistry = toolRegistry;
        this.customToolDefinitionService = customToolDefinitionService;
    }

    public ToolAuthorizationDecision authorize(
            String proposedToolName,
            CallSession session,
            IndustryType industry,
            boolean customerConfirmed
    ) {
        RegisteredTool tool = resolve(proposedToolName, session.getTenantId());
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

    private RegisteredTool resolve(String proposedToolName, String tenantId) {
        return toolRegistry.find(proposedToolName)
                .or(() -> customToolDefinitionService.findEnabled(tenantId, proposedToolName)
                        .map(CustomToolDefinition::toRegisteredTool))
                .orElse(null);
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
