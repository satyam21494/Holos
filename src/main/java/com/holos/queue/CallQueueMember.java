package com.holos.queue;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "call_queue_member")
public class CallQueueMember {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, unique = true, length = 80) private String memberId;
    @Column(nullable = false, length = 80) private String tenantId;
    @Column(nullable = false, length = 80) private String queueId;
    @Column(nullable = false, length = 120) private String userId;
    @Column(length = 120) private String teamName;
    @Column(nullable = false) private int priority;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private QueueMemberStatus memberStatus;
    @Column(nullable = false) private int activeCalls;
    @Column(nullable = false) private Instant createdAt;
    @Column(nullable = false) private Instant updatedAt;
    protected CallQueueMember() { }
    public CallQueueMember(String tenantId, String queueId, String userId, String teamName, int priority) {
        this.memberId = "member_" + UUID.randomUUID(); this.tenantId = tenantId; this.queueId = queueId;
        this.userId = userId; this.teamName = teamName; this.priority = priority;
        this.memberStatus = QueueMemberStatus.AVAILABLE; this.createdAt = Instant.now(); this.updatedAt = createdAt;
    }
    public void status(QueueMemberStatus status) { this.memberStatus = status; }
    public void incrementActiveCalls() { activeCalls++; }
    public void decrementActiveCalls() { activeCalls = Math.max(0, activeCalls - 1); }
    @PreUpdate void preUpdate() { updatedAt = Instant.now(); }
    public String getMemberId() { return memberId; } public String getTenantId() { return tenantId; }
    public String getQueueId() { return queueId; } public String getUserId() { return userId; }
    public String getTeamName() { return teamName; } public int getPriority() { return priority; }
    public QueueMemberStatus getMemberStatus() { return memberStatus; } public int getActiveCalls() { return activeCalls; }
    public Instant getCreatedAt() { return createdAt; } public Instant getUpdatedAt() { return updatedAt; }
}
