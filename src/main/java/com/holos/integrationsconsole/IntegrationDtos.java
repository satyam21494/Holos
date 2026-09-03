package com.holos.integrationsconsole;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class IntegrationDtos {
    private IntegrationDtos() { }

    public record ConfigField(String name, String label, boolean required, boolean secret, String hint) { }
    public record CatalogEntry(String id, String name, String category, boolean adapterAvailable,
                               String runtimeMode, boolean oauthSupported, boolean oauthConfigured,
                               List<String> directions, List<String> capabilities, List<String> limitations,
                               List<ConfigField> configFields, List<String> oauthScopes) { }
    public record Connection(String key, String provider, String category, String name, boolean enabled,
                             String runtimeMode, Instant createdAt, Instant expiresAt, String credentialStatus,
                             Diagnostic diagnostic) { }
    public record Diagnostic(String status, boolean readOnly, Instant checkedAt, String message,
                             Integer httpStatus, Long latencyMs, Instant lastSuccessfulAt) { }
    public record Dependency(String type, String id, String label, boolean blocking) { }
    public record Dependencies(String key, boolean canDisconnect, List<Dependency> dependencies) { }
    public record Mapping(String direction, boolean enabled, Map<String, String> fields) { }
    public record Confirmation(boolean confirmed, boolean acknowledgeDuplicateRisk) { }
    public record SyncRequest(boolean confirmed, String idempotencyKey, Map<String, Object> payload) { }
    public record Job(String id, String status, int attempts, Instant createdAt, Instant updatedAt,
                      String message, Instant nextAttemptAt) { }
    public record Activity(String id, String key, String action, String status, String actor,
                           String message, Instant occurredAt) { }
    public record OAuthStartRequest(String redirectUri, String name, String resource, boolean confirmed) { }
    public record OAuthStart(String authorizationUrl, Instant expiresAt, List<String> scopes) { }
    public record OAuthCallback(String state, String code, String redirectUri) { }
}
