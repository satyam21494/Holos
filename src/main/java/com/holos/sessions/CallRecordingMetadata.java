package com.holos.sessions;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "call_recording_metadata")
public class CallRecordingMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String sessionId;

    @Column(length = 80)
    private String tenantId;

    @Column(nullable = false, length = 40)
    private String provider;

    @Column(nullable = false, length = 160)
    private String providerRecordingId;

    @Column(length = 500)
    private String storageUri;

    @Column
    private Long durationSeconds;

    @Column(nullable = false)
    private boolean consentCaptured;

    @Column
    private Instant consentCapturedAt;

    @Column(nullable = false)
    private boolean encryptedStorage;

    @Column(length = 120)
    private String encryptionKeyId;

    @Column
    private Instant retentionUntil;

    @Column
    private Instant deletionRequestedAt;

    @Column
    private Instant exportRequestedAt;

    @Column(nullable = false)
    private Instant createdAt;

    protected CallRecordingMetadata() {
    }

    public CallRecordingMetadata(
            String sessionId,
            String provider,
            String providerRecordingId,
            String storageUri,
            Long durationSeconds,
            boolean consentCaptured
    ) {
        this.sessionId = sessionId;
        this.provider = provider;
        this.providerRecordingId = providerRecordingId;
        this.storageUri = storageUri;
        this.durationSeconds = durationSeconds;
        this.consentCaptured = consentCaptured;
        this.consentCapturedAt = consentCaptured ? Instant.now() : null;
        this.encryptedStorage = true;
        this.encryptionKeyId = System.getenv().getOrDefault("RECORDING_ENCRYPTION_KEY_ID", "oci-vault-required");
    }

    public CallRecordingMetadata(
            String tenantId,
            String sessionId,
            String provider,
            String providerRecordingId,
            String storageUri,
            Long durationSeconds,
            boolean consentCaptured
    ) {
        this(sessionId, provider, providerRecordingId, storageUri, durationSeconds, consentCaptured);
        this.tenantId = tenantId;
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public void markExportRequested(Instant requestedAt) {
        this.exportRequestedAt = requestedAt;
    }

    public void markDeletionRequested(Instant requestedAt) {
        this.deletionRequestedAt = requestedAt;
    }

    /** The actual fulfillment half of a deletion request — see {@code CallSessionRecord.redactPii}'s
     * own javadoc for the full reasoning (D2 in {@code docs/production-launch-roadmap.md}).
     * {@code storageUri} is the one field on this row that actually points at customer content (the
     * recording itself, wherever it's stored); clearing it here doesn't delete the underlying
     * object at that URI -- this codebase has no storage-provider deletion client for that, a real,
     * separate gap -- but it does stop this row from being a live pointer to it. */
    public void redact() {
        this.storageUri = null;
    }

    public Long getId() { return id; }
    public String getTenantId() { return tenantId; }
    public String getSessionId() { return sessionId; }
    public String getProvider() { return provider; }
    public String getProviderRecordingId() { return providerRecordingId; }
    public String getStorageUri() { return storageUri; }
    public Long getDurationSeconds() { return durationSeconds; }
    public boolean isConsentCaptured() { return consentCaptured; }
    public boolean isEncryptedStorage() { return encryptedStorage; }
    public Instant getCreatedAt() { return createdAt; }
}
