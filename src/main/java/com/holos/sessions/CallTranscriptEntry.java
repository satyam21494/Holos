package com.holos.sessions;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "call_transcript_entries")
public class CallTranscriptEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String sessionId;

    @Column(nullable = false)
    private int sequenceNumber;

    @Column(nullable = false, length = 40)
    private String speaker;

    @Column(nullable = false, length = 4000)
    @Convert(converter = RedactedTextEncryptionConverter.class)
    private String redactedText;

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

    protected CallTranscriptEntry() {
    }

    public CallTranscriptEntry(String sessionId, int sequenceNumber, String speaker, String redactedText) {
        this(sessionId, sequenceNumber, speaker, redactedText, null);
    }

    public CallTranscriptEntry(
            String sessionId,
            int sequenceNumber,
            String speaker,
            String redactedText,
            Instant retentionUntil
    ) {
        this.sessionId = sessionId;
        this.sequenceNumber = sequenceNumber;
        this.speaker = speaker;
        this.redactedText = redactedText;
        this.encryptedStorage = RedactedTextEncryptionConverter.isEncryptionEnabled();
        this.encryptionKeyId = System.getenv().getOrDefault("TRANSCRIPT_ENCRYPTION_KEY_ID", "local-or-unconfigured");
        this.retentionUntil = retentionUntil;
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public int getSequenceNumber() {
        return sequenceNumber;
    }

    public String getSpeaker() {
        return speaker;
    }

    public String getRedactedText() {
        return redactedText;
    }

    public boolean isEncryptedStorage() {
        return encryptedStorage;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void markExportRequested(Instant requestedAt) {
        this.exportRequestedAt = requestedAt;
    }

    public void markDeletionRequested(Instant requestedAt) {
        this.deletionRequestedAt = requestedAt;
    }

    /** The actual fulfillment half of a deletion request — see {@code CallSessionRecord.redactPii}'s
     * own javadoc for the full reasoning (D2 in {@code docs/production-launch-roadmap.md}).
     * {@code redactedText} is {@code nullable = false}, so this overwrites it with a fixed
     * tombstone rather than nulling it; the row (sequence number, speaker, timestamps) survives so
     * a call's turn-by-turn shape stays intelligible in history even once its content is gone. */
    public void redact() {
        this.redactedText = "[DELETED]";
    }
}
