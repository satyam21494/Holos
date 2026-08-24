package com.holos.tools.custom;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.industry.IndustryType;
import com.holos.net.PrivateAddressGuard;
import com.holos.tools.ToolAuthLevel;
import com.holos.tools.ToolIdempotency;
import com.holos.tools.ToolPiiClass;
import com.holos.tools.ToolRegistry;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * Tenant-scoped registration and lookup for custom webhook tools.
 *
 * <p>Two gates run at registration time, deliberately before a tool can ever be authorized or
 * called, the same "close the hole before the feature has a caller" discipline
 * {@code SafeUrlFetcher} already applied to knowledge-base URL ingestion:
 *
 * <ul>
 *   <li>the endpoint must resolve to a genuinely public address — a tenant declaring a webhook
 *       pointed at a loopback or private address, deliberately or by mistake, is the same SSRF
 *       surface as URL ingestion, just reached through a different feature
 *   <li>the declared name must not collide with a built-in tool ({@link ToolRegistry}), so a
 *       tenant can never shadow or override a platform tool by declaring one under the same name
 * </ul>
 *
 * <p>{@code requestSchemaJson} is validated only for well-formed JSON here, not full JSON-Schema
 * semantics (draft rules, {@code $ref} resolution) — a real gap, not full request-shape validation.
 * A malformed declaration is rejected at registration; a well-formed but semantically wrong schema
 * is not caught until a real caller supplies parameters that do not match it.
 */
@Service
public class CustomToolDefinitionService {

    private final CustomToolDefinitionRepository repository;
    private final ToolRegistry toolRegistry;
    private final ObjectMapper objectMapper;

    public CustomToolDefinitionService(
            CustomToolDefinitionRepository repository,
            ToolRegistry toolRegistry,
            ObjectMapper objectMapper
    ) {
        this.repository = repository;
        this.toolRegistry = toolRegistry;
        this.objectMapper = objectMapper;
    }

    public CustomToolDefinition register(
            String tenantId,
            String toolName,
            String description,
            Set<IndustryType> industries,
            String endpointUrl,
            String requestSchemaJson,
            ToolAuthLevel authLevel,
            ToolPiiClass piiClass,
            ToolIdempotency idempotency,
            boolean confirmationRequired,
            int timeoutMs,
            int maxAttempts
    ) {
        if (toolName == null || toolName.isBlank()) {
            throw new IllegalArgumentException("Tool name is required.");
        }
        if (toolRegistry.find(toolName).isPresent()) {
            throw new IllegalArgumentException(
                    "Tool name " + toolName + " is already a built-in tool and cannot be redeclared.");
        }
        if (repository.findByTenantIdAndToolName(tenantId, toolName).isPresent()) {
            throw new IllegalArgumentException(
                    "Tool " + toolName + " is already declared for this tenant.");
        }
        if (timeoutMs < 100 || timeoutMs > 60_000) {
            throw new IllegalArgumentException("Tool timeout must be between 100ms and 60000ms.");
        }
        if (maxAttempts < 1 || maxAttempts > 5) {
            throw new IllegalArgumentException("Tool maxAttempts must be between 1 and 5.");
        }
        validateEndpoint(endpointUrl);
        validateJsonSyntax(requestSchemaJson);

        CustomToolDefinition definition = new CustomToolDefinition(
                tenantId, toolName, description, industries, endpointUrl, requestSchemaJson,
                authLevel, piiClass, idempotency, confirmationRequired, timeoutMs, maxAttempts
        );
        // Forces RegisteredTool's own construction-time invariant (a state-changing tool must
        // require authentication) to fail at registration, not at the first authorize() call.
        definition.toRegisteredTool();
        return repository.save(definition);
    }

    /**
     * Filters by tenant and name together, so a tool declared by another tenant and one that was
     * never declared at all are indistinguishable to the caller — no row satisfies either query.
     */
    public Optional<CustomToolDefinition> findEnabled(String tenantId, String toolName) {
        return repository.findByTenantIdAndToolName(tenantId, toolName)
                .filter(CustomToolDefinition::isEnabled);
    }

    public List<CustomToolDefinition> listForTenant(String tenantId) {
        return repository.findByTenantId(tenantId);
    }

    public void disable(String tenantId, String toolName) {
        CustomToolDefinition definition = repository.findByTenantIdAndToolName(tenantId, toolName)
                .orElseThrow(() -> new IllegalArgumentException("Unknown custom tool: " + toolName));
        definition.disable();
        repository.save(definition);
    }

    private void validateEndpoint(String endpointUrl) {
        URI uri;
        try {
            uri = new URI(endpointUrl);
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("Malformed endpoint URL: " + endpointUrl);
        }
        String scheme = uri.getScheme();
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
            throw new IllegalArgumentException("Only http/https endpoints are supported: " + endpointUrl);
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new IllegalArgumentException("Endpoint URL has no host: " + endpointUrl);
        }
        // Deliberately does not hard-fail if the host cannot be resolved right now: DNS can be
        // provisioned after registration, and this check exists to catch an obviously bad
        // registration early, not to be the enforced boundary. WebhookToolInvoker re-resolves and
        // re-checks on every actual call — that is the real, always-current enforcement point, since
        // registration-time resolution is only a snapshot and could not catch a host that starts
        // resolving to a private address later anyway.
        try {
            InetAddress address = InetAddress.getByName(uri.getHost());
            if (PrivateAddressGuard.isBlocked(address)) {
                throw new IllegalArgumentException(
                        "Refusing to register a webhook pointed at a private, loopback, or link-local address: "
                                + uri.getHost());
            }
        } catch (UnknownHostException exception) {
            // Not resolvable right now is not evidence of anything malicious — let it through.
        }
    }

    private void validateJsonSyntax(String requestSchemaJson) {
        try {
            objectMapper.readTree(requestSchemaJson);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Request schema is not valid JSON: " + exception.getMessage());
        }
    }
}
