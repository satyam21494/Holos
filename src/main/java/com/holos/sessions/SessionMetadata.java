package com.holos.sessions;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "session_metadata")
public class SessionMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String tenantId;

    @Column(nullable = false, length = 120)
    private String sessionId;

    @Column(length = 120)
    private String userId;

    @Column(length = 120)
    private String customerId;

    @Column(length = 40)
    private String channel;

    @Column(length = 40)
    private String provider;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String metadataJson;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected SessionMetadata() {
    }

    public SessionMetadata(String tenantId, String sessionId, String userId, String customerId,
                           String channel, String provider, String metadataJson) {
        this.tenantId = tenantId;
        this.sessionId = sessionId;
        this.userId = userId;
        this.customerId = customerId;
        this.channel = channel;
        this.provider = provider;
        this.metadataJson = metadataJson == null ? "{}" : metadataJson;
    }

    public void update(String userId, String customerId, String channel, String provider, String metadataJson) {
        this.userId = userId;
        this.customerId = customerId;
        this.channel = channel;
        this.provider = provider;
        this.metadataJson = metadataJson == null ? "{}" : metadataJson;
    }

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        createdAt = createdAt == null ? now : createdAt;
        updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public String getTenantId() { return tenantId; }
    public String getSessionId() { return sessionId; }
    public String getUserId() { return userId; }
    public String getCustomerId() { return customerId; }
    public String getChannel() { return channel; }
    public String getProvider() { return provider; }
    public String getMetadataJson() { return metadataJson; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
