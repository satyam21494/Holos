package com.holos.tools.custom;

import com.holos.industry.IndustryType;
import com.holos.tools.RegisteredTool;
import com.holos.tools.ToolAuthLevel;
import com.holos.tools.ToolIdempotency;
import com.holos.tools.ToolPiiClass;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * A tenant's own declared tool: a name, a description, the industries it is offered to, an HTTP
 * endpoint, and the same authorization metadata a built-in {@link RegisteredTool} declares. Storing
 * this as data rather than Java code is the same move Stage 2 made for workflows via
 * {@code AgentVersion}/{@code FlowGraph} — a tenant can add a tool without a code deploy.
 *
 * <p>{@link #toRegisteredTool()} is the seam that keeps this from becoming a second, parallel
 * authorization system: it builds a real {@link RegisteredTool}, so it is checked by the exact same
 * constructor invariant every built-in tool is (a state-changing tool must require authentication),
 * and {@code ToolAuthorizationService} evaluates it with the exact same decision logic it already
 * applies to built-in tools.
 */
@Entity
@Table(name = "custom_tool_definition")
public class CustomToolDefinition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "custom_tool_id", nullable = false, unique = true, updatable = false, length = 80)
    private String customToolId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "tool_name", nullable = false, updatable = false, length = 100)
    private String toolName;

    @Column(nullable = false, length = 500)
    private String description;

    /** Comma-separated {@link IndustryType} slugs; blank means every industry, mirroring {@code RegisteredTool}. */
    @Column(nullable = false, length = 300)
    private String industries;

    @Column(name = "endpoint_url", nullable = false, length = 1000)
    private String endpointUrl;

    @Column(name = "request_schema_json", nullable = false, length = 8000)
    private String requestSchemaJson;

    @Column(name = "response_schema_json", length = 8000)
    private String responseSchemaJson;

    @Column(name = "credential_id", length = 80)
    private String credentialId;

    @jakarta.persistence.Version
    private long revision;

    @Enumerated(EnumType.STRING)
    @Column(name = "auth_level", nullable = false, length = 20)
    private ToolAuthLevel authLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "pii_class", nullable = false, length = 20)
    private ToolPiiClass piiClass;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ToolIdempotency idempotency;

    @Column(name = "confirmation_required", nullable = false)
    private boolean confirmationRequired;

    @Column(name = "timeout_ms", nullable = false)
    private int timeoutMs;

    @Column(name = "max_attempts", nullable = false)
    private int maxAttempts;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected CustomToolDefinition() {
    }

    public CustomToolDefinition(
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
        this.customToolId = "ctool_" + UUID.randomUUID();
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.toolName = Objects.requireNonNull(toolName, "toolName");
        this.description = Objects.requireNonNull(description, "description");
        this.industries = industries == null || industries.isEmpty()
                ? ""
                : industries.stream().map(IndustryType::slug).collect(Collectors.joining(","));
        this.endpointUrl = Objects.requireNonNull(endpointUrl, "endpointUrl");
        this.requestSchemaJson = Objects.requireNonNull(requestSchemaJson, "requestSchemaJson");
        this.authLevel = Objects.requireNonNull(authLevel, "authLevel");
        this.piiClass = Objects.requireNonNull(piiClass, "piiClass");
        this.idempotency = Objects.requireNonNull(idempotency, "idempotency");
        this.confirmationRequired = confirmationRequired;
        this.timeoutMs = timeoutMs;
        this.maxAttempts = maxAttempts;
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public void disable() {
        this.enabled = false;
    }

    void update(CustomToolDefinition validated, String responseSchemaJson, String credentialId) {
        this.description = validated.description;
        this.industries = validated.industries;
        this.endpointUrl = validated.endpointUrl;
        this.requestSchemaJson = validated.requestSchemaJson;
        this.authLevel = validated.authLevel;
        this.piiClass = validated.piiClass;
        this.idempotency = validated.idempotency;
        this.confirmationRequired = validated.confirmationRequired;
        this.timeoutMs = validated.timeoutMs;
        this.maxAttempts = validated.maxAttempts;
        this.responseSchemaJson = responseSchemaJson;
        this.credentialId = credentialId;
    }

    public String getResponseSchemaJson() { return responseSchemaJson; }
    public String getCredentialId() { return credentialId; }
    public long getRevision() { return revision; }
    void setEnabled(boolean enabled) { this.enabled = enabled; }

    /** The same "is this offered to this industry" rule {@code RegisteredTool} applies. */
    public Set<IndustryType> industrySet() {
        if (industries == null || industries.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(industries.split(","))
                .map(IndustryType::from)
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Builds the {@link RegisteredTool} view {@code ToolAuthorizationService} evaluates. Deliberately
     * re-runs {@code RegisteredTool}'s own construction-time invariant (a state-changing tool must
     * require authentication) on every call rather than trusting that {@link #authLevel} and
     * {@link #idempotency} were validated once at registration and can never drift.
     */
    public RegisteredTool toRegisteredTool() {
        return new RegisteredTool(
                toolName,
                description,
                industrySet(),
                null,
                authLevel,
                piiClass,
                idempotency,
                confirmationRequired,
                Duration.ofMillis(timeoutMs),
                maxAttempts,
                "CustomToolInvoked",
                false
        );
    }

    public Long getId() {
        return id;
    }

    public String getCustomToolId() {
        return customToolId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getToolName() {
        return toolName;
    }

    public String getDescription() {
        return description;
    }

    public String getEndpointUrl() {
        return endpointUrl;
    }

    public String getRequestSchemaJson() {
        return requestSchemaJson;
    }

    public ToolAuthLevel getAuthLevel() {
        return authLevel;
    }

    public ToolPiiClass getPiiClass() {
        return piiClass;
    }

    public ToolIdempotency getIdempotency() {
        return idempotency;
    }

    public boolean isConfirmationRequired() {
        return confirmationRequired;
    }

    public int getTimeoutMs() {
        return timeoutMs;
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
