package com.holos.operations;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "qa_reviewer_queue")
public class ReviewerQueueItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id; @Column(nullable = false, unique = true) private String queueId; @Column(nullable = false) private String tenantId; @Column(nullable = false) private String sessionId; @Column(nullable = false) private String rubricId; @Enumerated(EnumType.STRING) @Column(nullable = false) private ReviewerQueueStatus status; private String assignedTo; private String notes; @Column(nullable = false) private Instant createdAt; private Instant claimedAt; private Instant completedAt;
    protected ReviewerQueueItem() {}
    public ReviewerQueueItem(String tenantId, String sessionId, String rubricId) { this.queueId = "qaq_" + UUID.randomUUID(); this.tenantId = tenantId; this.sessionId = sessionId; this.rubricId = rubricId; this.status = ReviewerQueueStatus.PENDING; this.createdAt = Instant.now(); }
    public void claim(String actor) { status = ReviewerQueueStatus.CLAIMED; assignedTo = actor; claimedAt = Instant.now(); }
    public void complete(String actor, String notes) { status = ReviewerQueueStatus.COMPLETED; assignedTo = actor; this.notes = notes; completedAt = Instant.now(); }
    public String getQueueId() { return queueId; } public String getTenantId() { return tenantId; } public String getSessionId() { return sessionId; } public String getRubricId() { return rubricId; } public ReviewerQueueStatus getStatus() { return status; } public String getAssignedTo() { return assignedTo; } public String getNotes() { return notes; } public Instant getCreatedAt() { return createdAt; } public Instant getClaimedAt() { return claimedAt; } public Instant getCompletedAt() { return completedAt; }
}
