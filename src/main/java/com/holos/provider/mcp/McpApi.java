package com.holos.provider.mcp;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class McpApi {
    private McpApi() {}

    public record SaveConnector(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 2000) String endpointUrl,
            @Size(max = 4000) String bearerToken,
            boolean clearBearerToken,
            @NotNull Boolean enabled) {
        @Override public String toString() { return "SaveConnector[redacted]"; }
    }

    public record Connector(String id, String name, String endpointUrl, boolean enabled,
                            boolean credentialConfigured, long revision, int toolCount,
                            String protocolVersion, String lastTestStatus, Instant lastTestAt,
                            Instant createdAt, Instant updatedAt, boolean graphImportSupported,
                            List<String> limitations) {}

    public record ApprovalRequest(@NotBlank @Size(max = 128) String toolName,
                                  @NotNull JsonNode arguments) {
        @Override public String toString() { return "ApprovalRequest[redacted]"; }
    }
    public record Approval(String approvalToken, Instant expiresAt, String toolName, String warning) {}
    public record CallRequest(@NotBlank @Size(max = 128) String toolName,
                              @NotNull JsonNode arguments,
                              @NotBlank @Size(max = 100) String approvalToken,
                              boolean confirmed) {
        @Override public String toString() { return "CallRequest[redacted]"; }
    }
    public record Discovery(boolean success, String status, Connector connector, JsonNode tools) {}
    public record CallResult(boolean success, String status, JsonNode result, boolean redacted,
                             long durationMs) {}
    public record Activity(String id, String action, String status, String actor, String toolName,
                           long durationMs, Instant occurredAt) {}
    public record Dependencies(boolean graphImportSupported, int referenceCount, List<String> references) {}
}
