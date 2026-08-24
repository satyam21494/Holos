package com.holos.tools.custom;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.domain.CallSession;
import com.holos.industry.IndustryType;
import com.holos.service.ToolCallResult;
import com.holos.tools.ToolAuthorizationDecision;
import com.holos.tools.ToolAuthorizationService;
import com.holos.tools.ToolIdempotency;
import com.holos.tools.RegisteredTool;
import java.time.Duration;
import java.util.LinkedHashMap;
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

        return invokeWithRetry(definition, toolName, params);
    }

    /**
     * Retries are bounded by the declaration and are never applied to non-idempotent tools. The
     * timeout is enforced by {@link WebhookToolInvoker} on every individual attempt, so a slow
     * endpoint cannot consume an unbounded portion of the conversation turn.
     */
    private ToolCallResult invokeWithRetry(
            CustomToolDefinition definition, String toolName, Map<String, Object> params
    ) {
        RegisteredTool registeredTool = definition.toRegisteredTool();
        int maxAttempts = registeredTool.idempotency() == ToolIdempotency.NON_IDEMPOTENT
                ? 1
                : registeredTool.maxAttempts();
        String jsonBody = writeJson(params);
        WebhookToolResult lastResponse = null;
        String lastError = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                WebhookToolResult response = webhookToolInvoker.invoke(
                        definition.getEndpointUrl(), jsonBody, registeredTool.timeout());
                lastResponse = response;
                if (response.successful()) {
                    return new ToolCallResult(
                            toolName, true, true, null, "Done.", payload(response, attempt, maxAttempts));
                }
            } catch (WebhookInvocationException exception) {
                lastError = exception.getMessage();
            }
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("attempts", maxAttempts);
        payload.put("maxAttempts", maxAttempts);
        if (lastResponse != null) {
            payload.put("statusCode", lastResponse.statusCode());
            payload.put("responseBody", lastResponse.body());
        }
        if (lastError != null) {
            payload.put("error", lastError);
        }
        return new ToolCallResult(
                toolName, true, false, null, "The request could not be completed.", Map.copyOf(payload));
    }

    private Map<String, Object> payload(WebhookToolResult response, int attempts, int maxAttempts) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("statusCode", response.statusCode());
        payload.put("responseBody", response.body());
        payload.put("attempts", attempts);
        payload.put("maxAttempts", maxAttempts);
        return Map.copyOf(payload);
    }

    private String writeJson(Map<String, Object> params) {
        try {
            return objectMapper.writeValueAsString(params == null ? Map.of() : params);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize tool parameters.", exception);
        }
    }
}
