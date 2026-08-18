package com.holos.apikey;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;

/**
 * One self-serve, DB-backed tenant credential. Only {@link #hashedKey} is ever persisted — the
 * plaintext key is generated once in {@link ApiKeyService#issue}, returned to the caller in that
 * one response, and never stored or logged anywhere, the same "shown once" discipline
 * {@code WebhookSubscription}'s signing secret already established.
 *
 * <p>Distinct from {@code agent.security.tenant-api-keys}, the pre-existing static, ops-configured
 * map {@code ServiceApiKeyAuthenticationFilter} already checked: that map is for credentials an
 * operator hand-provisions into config/secrets ahead of time, while this table is for credentials a
 * tenant issues themselves, at any time, through the API. {@code ServiceApiKeyAuthenticationFilter}
 * now checks both sources against the same {@code X-Service-Api-Key} header.
 */
@Entity
@Table(name = "tenant_api_key")
public class ApiKey {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(length = 160)
    private String label;

    @Column(name = "key_prefix", nullable = false, updatable = false, length = 16)
    private String keyPrefix;

    @Column(name = "hashed_key", nullable = false, updatable = false, unique = true, length = 64)
    private String hashedKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "last_used_at")
    private Instant lastUsedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected ApiKey() {
    }

    public ApiKey(String tenantId, String label, String keyPrefix, String hashedKey) {
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.label = label;
        this.keyPrefix = Objects.requireNonNull(keyPrefix, "keyPrefix");
        this.hashedKey = Objects.requireNonNull(hashedKey, "hashedKey");
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public void markUsedNow() {
        this.lastUsedAt = Instant.now();
    }

    public void revoke() {
        this.revokedAt = Instant.now();
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public Long getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getLabel() {
        return label;
    }

    public String getKeyPrefix() {
        return keyPrefix;
    }

    public String getHashedKey() {
        return hashedKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastUsedAt() {
        return lastUsedAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }
}
