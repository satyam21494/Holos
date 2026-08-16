package com.holos.tools.custom;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.domain.CallSession;
import com.holos.industry.IndustryType;
import com.holos.service.ToolCallResult;
import com.holos.tools.ToolAuthorizationDecision;
import com.holos.tools.ToolAuthorizationService;
import java.time.Duration;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Executes a tenant's custom webhook tool. Every call passes through the unmodified
 * {@code ToolAuthorizationService} gate first — the same instance, the same decision rules, that
 * every built-in tool call already passes through — which is what "calls flow through the existing
 * authorization gate unchanged" means here: the rules that decide allow/deny/confirm never had to
 * change, only what counts as a "registered tool" for the gate to look up.
 */
@Service
public class CustomToolExecutionService {

    private final CustomToolDefinitionService customToolDefinitionService;
    private final ToolAuthorizationService toolAuthorizationService;
    private final WebhookToolInvoker webhookToolInvoker;
    private final ObjectMapper objectMapper;

    public CustomToolExecutionService(
            CustomToolDefinitionService customToolDefinitionService,
            ToolAuthorizationService toolAuthorizationService,
            WebhookToolInvoker webhookToolInvoker,
            ObjectMapper objectMapper
    ) {
        this.customToolDefinitionService = customToolDefinitionService;
        this.toolAuthorizationService = toolAuthorizationService;
        this.webhookToolInvoker = webhookToolInvoker;
        this.objectMapper = objectMapper;
    }

    public ToolCallResult execute(
            CallSession session,
            IndustryType industry,
            String toolName,
            Map<String, Object> params
    ) {
        CustomToolDefinition definition = customToolDefinitionService
                .findEnabled(session.getTenantId(), toolName)
                .orElse(null);
        if (definition == null) {
            return ToolCallResult.notExecuted("Tool is not registered: " + toolName);
        }

        ToolAuthorizationDecision decision = toolAuthorizationService.authorize(
                toolName, session, industry, session.isPendingActionConfirmed());
        if (!decision.allowed()) {
            return ToolCallResult.notExecuted(decision.denialReason());
        }
        if (decision.confirmationRequired()) {
            return ToolCallResult.confirmationRequired(
                    toolName, "Just to confirm: should I go ahead with " + definition.getDescription() + "?");
        }

        try {
            WebhookToolResult result = webhookToolInvoker.invoke(
                    definition.getEndpointUrl(), writeJson(params), Duration.ofMillis(definition.getTimeoutMs()));
            return new ToolCallResult(
                    toolName,
                    true,
                    result.successful(),
                    null,
                    result.successful() ? "Done." : "The request could not be completed.",
                    Map.of("statusCode", result.statusCode(), "responseBody", result.body())
            );
        } catch (WebhookInvocationException exception) {
            return new ToolCallResult(
                    toolName, true, false, null,
                    "The request could not be completed.",
                    Map.of("error", exception.getMessage())
            );
        }
    }

    private String writeJson(Map<String, Object> params) {
        try {
            return objectMapper.writeValueAsString(params == null ? Map.of() : params);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize tool parameters.", exception);
        }
    }
}
