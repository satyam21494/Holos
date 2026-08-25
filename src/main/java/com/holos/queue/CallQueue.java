package com.holos.queue;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "call_queue")
public class CallQueue {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, unique = true, length = 80) private String queueId;
    @Column(nullable = false, length = 80) private String tenantId;
    @Column(nullable = false, length = 120) private String name;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private QueueStrategy strategy;
    @Column(nullable = false) private int maxWaitSeconds;
    @Column(nullable = false) private boolean active;
    @Column(nullable = false) private Instant createdAt;
    protected CallQueue() { }
    public CallQueue(String tenantId, String name, QueueStrategy strategy, int maxWaitSeconds) {
        this.queueId = "queue_" + UUID.randomUUID(); this.tenantId = tenantId; this.name = name;
        this.strategy = strategy == null ? QueueStrategy.LEAST_BUSY : strategy;
        this.maxWaitSeconds = Math.max(1, maxWaitSeconds); this.active = true; this.createdAt = Instant.now();
    }
    public String getQueueId() { return queueId; } public String getTenantId() { return tenantId; }
    public String getName() { return name; } public QueueStrategy getStrategy() { return strategy; }
    public int getMaxWaitSeconds() { return maxWaitSeconds; } public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public void deactivate() { active = false; }
}
