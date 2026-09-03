package com.holos.tools.custom;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.provider.telephony.EncryptedCredentialConverter;
import jakarta.persistence.EntityNotFoundException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomToolCredentialService {
    private final CustomToolCredentialRepository credentials;
    private final CustomToolDefinitionRepository tools;
    private final ObjectMapper mapper;
    private final CustomToolAudit audit;

    public CustomToolCredentialService(CustomToolCredentialRepository credentials,
            CustomToolDefinitionRepository tools, ObjectMapper mapper, CustomToolAudit audit) {
        this.credentials = credentials; this.tools = tools; this.mapper = mapper; this.audit = audit;
    }
    public record Response(String credentialId, String name, String authType, String headerName,
            Set<String> allowedToolNames, String allowedOrigin, boolean enabled, Instant expiresAt,
            Instant createdAt, Instant updatedAt) {}

    public List<Response> list(String tenant) {
        return credentials.findByTenantIdOrderByCreatedAtDesc(tenant).stream().map(this::response).toList();
    }

    @Transactional
    public Response save(String tenant, String id, ToolCredentialRequest request) {
        EncryptedCredentialConverter.ensureConfigured();
        CustomToolCredential credential = id == null ? new CustomToolCredential(tenant) : require(tenant, id);
        if (id == null && (request.secret() == null || request.secret().isBlank())) {
            throw new IllegalArgumentException("A credential secret is required.");
        }
        if (request.secret() != null && (request.secret().isBlank() || request.secret().chars().anyMatch(c -> c < 32 || c == 127))) {
            throw new IllegalArgumentException("Credential secret must be nonblank and contain no control characters.");
        }
        if (request.secret() == null && !request.authType().equals(credential.getAuthType())) {
            throw new IllegalArgumentException("Changing authentication type requires a new secret.");
        }
        if ("BASIC".equals(request.authType()) && request.secret() != null && !request.secret().contains(":")) {
            throw new IllegalArgumentException("Basic credentials must contain username:password.");
        }
        if ("HEADER".equals(request.authType())) {
            String header = request.headerName();
            if (header == null || !header.matches("[A-Za-z][A-Za-z0-9-]{0,99}")
                    || Set.of("host", "connection", "content-length", "content-type", "transfer-encoding", "cookie",
                        "proxy-authorization", "authorization", "user-agent", "idempotency-key").contains(header.toLowerCase(Locale.ROOT))
                    || header.toLowerCase(Locale.ROOT).startsWith("sec-") || header.toLowerCase(Locale.ROOT).startsWith("proxy-")) {
                throw new IllegalArgumentException("Use a dedicated API-key header, not a reserved HTTP header.");
            }
        }
        String origin = origin(request.allowedOrigin());
        URI uri = URI.create(request.allowedOrigin());
        if (uri.getRawQuery() != null || uri.getRawFragment() != null || (uri.getRawPath() != null
                && !uri.getRawPath().isEmpty() && !"/".equals(uri.getRawPath()))) {
            throw new IllegalArgumentException("Credential scope must be an HTTPS origin without a path or query.");
        }
        try {
            credential.update(request, mapper.writeValueAsString(request.allowedToolNames()), origin);
        } catch (com.fasterxml.jackson.core.JsonProcessingException exception) {
            throw new IllegalArgumentException("Invalid credential scope.");
        }
        credentials.saveAndFlush(credential);
        audit.record(tenant, id == null ? "CUSTOM_TOOL_CREDENTIAL_CREATED" : "CUSTOM_TOOL_CREDENTIAL_UPDATED",
                credential.getCredentialId(), Map.of("rotated", Boolean.toString(request.secret() != null)));
        return response(credential);
    }

    @Transactional
    public void disable(String tenant, String id, boolean confirm) {
        var credential = require(tenant, id);
        var dependencies = tools.findByTenantId(tenant).stream()
                .filter(t -> t.isEnabled() && id.equals(t.getCredentialId())).map(CustomToolDefinition::getToolName).toList();
        if (!confirm && !dependencies.isEmpty()) {
            throw new CustomToolConflictException("Credential is used by enabled tools; explicit confirmation required.", dependencies);
        }
        credential.disable(); credentials.save(credential);
        audit.record(tenant, "CUSTOM_TOOL_CREDENTIAL_DISABLED", id,
                Map.of("confirmed", Boolean.toString(confirm), "affectedTools", Integer.toString(dependencies.size())));
    }

    public void validateReference(String tenant, String id, String toolName, String endpoint) {
        if (id == null || id.isBlank()) return;
        var credential = require(tenant, id);
        if (!credential.isEnabled() || (credential.getExpiresAt() != null && !credential.getExpiresAt().isAfter(Instant.now()))) {
            throw new IllegalArgumentException("Credential is disabled or expired.");
        }
        if (!names(credential).contains(toolName) || !credential.getAllowedOrigin().equals(origin(endpoint))) {
            throw new IllegalArgumentException("Credential scope does not allow this tool and endpoint origin.");
        }
    }

    Map<String, String> headers(CustomToolDefinition tool) {
        if (tool.getCredentialId() == null) return Map.of();
        validateReference(tool.getTenantId(), tool.getCredentialId(), tool.getToolName(), tool.getEndpointUrl());
        var credential = require(tool.getTenantId(), tool.getCredentialId());
        return switch (credential.getAuthType()) {
            case "BEARER" -> Map.of("Authorization", "Bearer " + credential.secret());
            case "BASIC" -> Map.of("Authorization", "Basic " + Base64.getEncoder().encodeToString(credential.secret().getBytes(StandardCharsets.UTF_8)));
            case "HEADER" -> Map.of(credential.getHeaderName(), credential.secret());
            default -> throw new IllegalArgumentException("Unsupported credential authentication type.");
        };
    }

    private CustomToolCredential require(String tenant, String id) {
        return credentials.findByTenantIdAndCredentialId(tenant, id)
                .orElseThrow(() -> new EntityNotFoundException("Unknown credential."));
    }
    private Set<String> names(CustomToolCredential credential) {
        try { return mapper.readValue(credential.getAllowedToolNamesJson(), new TypeReference<Set<String>>() {}); }
        catch (com.fasterxml.jackson.core.JsonProcessingException e) { throw new IllegalStateException("Invalid stored credential scope."); }
    }
    private Response response(CustomToolCredential c) {
        return new Response(c.getCredentialId(), c.getName(), c.getAuthType(), c.getHeaderName(), names(c),
                c.getAllowedOrigin(), c.isEnabled(), c.getExpiresAt(), c.getCreatedAt(), c.getUpdatedAt());
    }
    private String origin(String endpoint) {
        URI uri;
        try { uri = URI.create(endpoint); } catch (IllegalArgumentException e) { throw new IllegalArgumentException("Invalid credential origin."); }
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null) {
            throw new IllegalArgumentException("Credentials require an HTTPS endpoint without URL credentials.");
        }
        return "https://" + uri.getHost().toLowerCase(Locale.ROOT) + (uri.getPort() == -1 || uri.getPort() == 443 ? "" : ":" + uri.getPort());
    }
}
