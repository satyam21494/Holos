package com.holos.webhook;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * A tenant-registered target for the generic webhook mechanism Make/n8n/GoHighLevel (or a tenant's
 * own endpoint) all consume identically — a URL and an optional event-type filter, matching the
 * plan doc's own "webhook-shaped, low effort" framing: no per-platform integration code, just a
 * signed JSON POST any of them can receive.
 */
@Entity
@Table(name = "webhook_subscription")
public class WebhookSubscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "target_url", nullable = false, length = 2000)
    private String targetUrl;

    /** Comma-separated outbox event type names; {@code null} matches every event type for this
     * tenant. See {@link #matches(String)}. */
    @Column(name = "event_types", length = 2000)
    private String eventTypes;

    @Column(nullable = false, length = 200)
    private String secret;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected WebhookSubscription() {
    }

    public WebhookSubscription(String tenantId, String targetUrl, String eventTypes, String secret) {
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.targetUrl = Objects.requireNonNull(targetUrl, "targetUrl");
        this.eventTypes = eventTypes == null || eventTypes.isBlank() ? null : eventTypes;
        this.secret = Objects.requireNonNull(secret, "secret");
        this.enabled = true;
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public void disable() {
        this.enabled = false;
    }

    /** {@code null} {@link #eventTypes} (the default) matches every event type. Otherwise the
     * event's type must appear, exactly, in the comma-separated list — a plain, case-sensitive
     * match against {@code OutboxEvent.type}'s own free-text vocabulary, not a pattern language
     * this codebase has no other precedent for. */
    public boolean matches(String eventType) {
        if (eventTypes == null) {
            return true;
        }
        return eventTypeSet().contains(eventType);
    }

    private Set<String> eventTypeSet() {
        return Arrays.stream(eventTypes.split(","))
                .map(String::trim)
                .filter(type -> !type.isEmpty())
                .collect(java.util.stream.Collectors.toSet());
    }

    public Long getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getTargetUrl() {
        return targetUrl;
    }

    public String getEventTypes() {
        return eventTypes;
    }

    public List<String> eventTypeList() {
        return eventTypes == null ? List.of() : List.copyOf(eventTypeSet());
    }

    public String getSecret() {
        return secret;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
