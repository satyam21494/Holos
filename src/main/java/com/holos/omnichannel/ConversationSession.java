package com.holos.omnichannel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "conversation_session")
public class ConversationSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "external_session_id", nullable = false, length = 120)
    private String externalSessionId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ConversationChannel channel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ConversationStatus status;

    @Column(name = "customer_id", length = 120)
    private String customerId;

    @Column(name = "phone_number", length = 30)
    private String phoneNumber;

    @Column(name = "campaign_id")
    private Long campaignId;

    @Column(name = "current_intent", length = 120)
    private String currentIntent;

    @Column(length = 1600)
    private String summary;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "last_activity_at", nullable = false)
    private Instant lastActivityAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ConversationSession() {
    }

    public ConversationSession(
            String tenantId,
            String externalSessionId,
            ConversationChannel channel,
            String customerId,
            String phoneNumber,
            Long campaignId
    ) {
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.externalSessionId = Objects.requireNonNull(externalSessionId, "externalSessionId");
        this.channel = Objects.requireNonNull(channel, "channel");
        this.status = ConversationStatus.ACTIVE;
        this.customerId = customerId;
        this.phoneNumber = phoneNumber;
        this.campaignId = campaignId;
        this.startedAt = Instant.now();
        this.lastActivityAt = this.startedAt;
    }

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        this.startedAt = this.startedAt == null ? now : this.startedAt;
        this.lastActivityAt = this.lastActivityAt == null ? this.startedAt : this.lastActivityAt;
        this.createdAt = this.createdAt == null ? now : this.createdAt;
        this.updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = Instant.now();
    }

    public void touch() {
        this.lastActivityAt = Instant.now();
        if (status == ConversationStatus.WAITING) {
            this.status = ConversationStatus.ACTIVE;
        }
    }

    public void updateIntent(String intent) {
        this.currentIntent = intent;
        touch();
    }

    public void updateSummary(String summary) {
        this.summary = summary;
        touch();
    }

    public void complete() {
        this.status = ConversationStatus.COMPLETED;
        this.endedAt = Instant.now();
        this.lastActivityAt = this.endedAt;
    }

    public Long getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getExternalSessionId() {
        return externalSessionId;
    }

    public ConversationChannel getChannel() {
        return channel;
    }

    public ConversationStatus getStatus() {
        return status;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public Long getCampaignId() {
        return campaignId;
    }

    public String getCurrentIntent() {
        return currentIntent;
    }

    public String getSummary() {
        return summary;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getLastActivityAt() {
        return lastActivityAt;
    }

    public Instant getEndedAt() {
        return endedAt;
    }
}
