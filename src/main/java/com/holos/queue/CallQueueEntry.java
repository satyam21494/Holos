package com.holos.queue;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "call_queue_entry")
public class CallQueueEntry {
    @Id @Column(length = 80) private String entryId;
    @Column(nullable = false, length = 80) private String tenantId;
    @Column(nullable = false, length = 80) private String queueId;
    @Column(nullable = false, length = 120) private String sessionId;
    @Column(nullable = false) private int priority;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private QueueEntryStatus entryStatus;
    @Column(length = 120) private String assignedUserId;
    @Column(nullable = false) private Instant enqueuedAt;
    private Instant offeredAt; private Instant connectedAt; private Instant completedAt;
    protected CallQueueEntry() { }
    public CallQueueEntry(String tenantId, String queueId, String sessionId, int priority) {
        this.entryId = "entry_" + UUID.randomUUID(); this.tenantId = tenantId; this.queueId = queueId;
        this.sessionId = sessionId; this.priority = priority; this.entryStatus = QueueEntryStatus.WAITING; this.enqueuedAt = Instant.now();
    }
    public void offer(String userId) { assignedUserId = userId; entryStatus = QueueEntryStatus.OFFERED; offeredAt = Instant.now(); }
    public void accept() { entryStatus = QueueEntryStatus.CONNECTED; connectedAt = Instant.now(); }
    public void abandon() { entryStatus = QueueEntryStatus.ABANDONED; completedAt = Instant.now(); }
    public void complete() { entryStatus = QueueEntryStatus.COMPLETED; completedAt = Instant.now(); }
    public String getEntryId() { return entryId; } public String getTenantId() { return tenantId; }
    public String getQueueId() { return queueId; } public String getSessionId() { return sessionId; }
    public int getPriority() { return priority; } public QueueEntryStatus getEntryStatus() { return entryStatus; }
    public String getAssignedUserId() { return assignedUserId; } public Instant getEnqueuedAt() { return enqueuedAt; }
    public Instant getOfferedAt() { return offeredAt; } public Instant getConnectedAt() { return connectedAt; }
    public Instant getCompletedAt() { return completedAt; }
}
