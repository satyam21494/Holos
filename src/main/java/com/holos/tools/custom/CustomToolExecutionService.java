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
    @org.springframework.beans.factory.annotation.Autowired private CustomToolCredentialService credentials;
    @org.springframework.beans.factory.annotation.Autowired private CustomToolActivityService activity;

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
        return executeTracked(session, industry, toolName, params, "RUNTIME", session.isPendingActionConfirmed()).result();
    }

    public record Outcome(ToolCallResult result, CustomToolExecution activity) {}

    Outcome executeTracked(CallSession session, IndustryType industry, String toolName,
            Map<String, Object> params, String source, boolean confirmed) {
        CustomToolExecution entry = activity == null ? null : activity.begin(session, toolName, source, params == null ? 0 : params.size());
        CustomToolDefinition definition = customToolDefinitionService
                .findEnabled(session.getTenantId(), toolName)
                .orElse(null);
        if (definition == null) {
            return finish(entry, ToolCallResult.notExecuted("Tool is not registered: " + toolName), "DENIED", "Tool unavailable.");
        }

        ToolAuthorizationDecision decision = toolAuthorizationService.authorize(
                toolName, session, industry, confirmed);
        if (!decision.allowed()) {
            return finish(entry, ToolCallResult.notExecuted(decision.denialReason()), "DENIED", "Customer authorization did not pass.");
        }
        if (decision.confirmationRequired()) {
            return finish(entry, ToolCallResult.confirmationRequired(
                    toolName, "Just to confirm: should I go ahead with " + definition.getDescription() + "?"),
                    "CONFIRMATION_REQUIRED", "Explicit confirmation required.");
        }

        try {
            new ToolSchemaValidator(objectMapper).validate(definition.getRequestSchemaJson(), params == null ? Map.of() : params);
            String body = writeJson(params);
            if (body.length() > 65536) throw new IllegalArgumentException("Request exceeds size limit.");
            if (definition.getCredentialId() != null) {
                if (credentials == null) throw new IllegalArgumentException("Credential vault unavailable.");
                credentials.validateReference(session.getTenantId(), definition.getCredentialId(), toolName, definition.getEndpointUrl());
            }
        } catch (RuntimeException exception) {
            return finish(entry, ToolCallResult.notExecuted("Input schema or credential scope validation failed."),
                    "VALIDATION_FAILED", "Input schema or credential scope validation failed; values omitted.");
        }
        ToolCallResult result;
        try { result = invokeWithRetry(definition, toolName, params); }
        catch (RuntimeException exception) {
            result = new ToolCallResult(toolName, true, false, null, "The request could not be completed.", Map.of("error", "Execution failed."));
        }
        return finish(entry, result, result.success() ? "SUCCEEDED" : "FAILED",
                result.success() ? "Response accepted; all values omitted." : "Upstream request or response validation failed; values omitted.");
    }

    private Outcome finish(CustomToolExecution entry, ToolCallResult result, String status, String summary) {
        if (entry != null) {
            Object code = result.safePayload().get("statusCode");
            Object attempts = result.safePayload().get("attempts");
            entry = activity.finish(entry, status, code instanceof Number n ? n.intValue() : null,
                    attempts instanceof Number n ? n.intValue() : 0, summary);
        }
        return new Outcome(result, entry);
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
        String idempotencyKey = java.util.UUID.randomUUID().toString();
        int completedAttempts = 0;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            completedAttempts = attempt;
            try {
                Map<String, String> headers = new LinkedHashMap<>();
                if (credentials != null) headers.putAll(credentials.headers(definition));
                if (credentials != null && registeredTool.idempotency() == ToolIdempotency.IDEMPOTENT_KEYED) {
                    headers.put("Idempotency-Key", idempotencyKey);
                }
                WebhookToolResult response = headers.isEmpty()
                        ? webhookToolInvoker.invoke(definition.getEndpointUrl(), jsonBody, registeredTool.timeout())
                        : webhookToolInvoker.invoke(definition.getEndpointUrl(), jsonBody, registeredTool.timeout(), headers);
                lastResponse = response;
                if (response.successful()) {
                    if (definition.getResponseSchemaJson() != null) {
                        try { new ToolSchemaValidator(objectMapper).validateJson(definition.getResponseSchemaJson(), response.body()); }
                        catch (IllegalArgumentException e) {
                            return new ToolCallResult(toolName, true, false, null, "Tool response did not match its schema.",
                                    Map.of("statusCode", response.statusCode(), "attempts", attempt, "maxAttempts", maxAttempts));
                        }
                    }
                    return new ToolCallResult(
                            toolName, true, true, null, "Done.", payload(response, attempt, maxAttempts, headers));
                }
                if (response.statusCode() != 429 && response.statusCode() < 500) break;
            } catch (WebhookInvocationException exception) {
                lastError = "Webhook request failed.";
            }
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("attempts", completedAttempts);
        payload.put("maxAttempts", maxAttempts);
        if (lastResponse != null) {
            payload.put("statusCode", lastResponse.statusCode());
            payload.put("responseBody", "[response omitted]");
        }
        if (lastError != null) {
            payload.put("error", lastError);
        }
        return new ToolCallResult(
                toolName, true, false, null, "The request could not be completed.", Map.copyOf(payload));
    }

    private Map<String, Object> payload(WebhookToolResult response, int attempts, int maxAttempts, Map<String, String> headers) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("statusCode", response.statusCode());
        // Authenticated upstreams can echo credentials under arbitrary keys. Do not expose their body.
        payload.put("responseBody", headers.keySet().stream().anyMatch(k -> !k.equals("Idempotency-Key"))
                ? "[authenticated response omitted]" : response.body());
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
