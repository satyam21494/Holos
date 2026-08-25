package com.holos.sessions;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "call_summary_note")
public class CallSummaryNote {
    @Id @Column(length = 80) private String noteId;
    @Column(nullable = false, length = 80) private String tenantId;
    @Column(nullable = false, length = 120) private String sessionId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private CallSummarySource source;
    @Column(length = 4000) private String summary;
    @Column(length = 240) private String outcome;
    @Column(length = 120) private String intent;
    @Column(length = 4000) private String noteText;
    @Column(nullable = false, length = 120) private String author;
    @Column(nullable = false) private Instant createdAt;
    @Column(nullable = false) private Instant updatedAt;
    protected CallSummaryNote() { }
    public CallSummaryNote(String tenantId, String sessionId, CallSummarySource source, String summary, String outcome,
                           String intent, String noteText, String author) {
        this.noteId = "note_" + UUID.randomUUID(); this.tenantId = tenantId; this.sessionId = sessionId; this.source = source;
        this.summary = summary; this.outcome = outcome; this.intent = intent; this.noteText = noteText; this.author = author;
        this.createdAt = Instant.now(); this.updatedAt = createdAt;
    }
    public void update(String summary, String outcome, String intent, String noteText, String author) {
        this.summary = summary; this.outcome = outcome; this.intent = intent; this.noteText = noteText; this.author = author;
    }
    @PreUpdate void preUpdate() { updatedAt = Instant.now(); }
    public String getNoteId() { return noteId; } public String getTenantId() { return tenantId; }
    public String getSessionId() { return sessionId; } public CallSummarySource getSource() { return source; }
    public String getSummary() { return summary; } public String getOutcome() { return outcome; }
    public String getIntent() { return intent; } public String getNoteText() { return noteText; }
    public String getAuthor() { return author; } public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
