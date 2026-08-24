package com.holos.omnichannel;

import com.holos.sessions.RedactedTextEncryptionConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "conversation_message")
public class ConversationMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "conversation_id", nullable = false, updatable = false)
    private Long conversationId;

    @Column(name = "sequence_number", nullable = false, updatable = false)
    private int sequenceNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ConversationDirection direction;

    @Column(name = "sender_type", nullable = false, length = 30)
    private String senderType;

    @Convert(converter = RedactedTextEncryptionConverter.class)
    @Column(name = "redacted_content", nullable = false, length = 4000)
    private String redactedContent;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_status", nullable = false, length = 20)
    private ConversationMessageStatus deliveryStatus;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected ConversationMessage() {
    }

    public ConversationMessage(
            String tenantId,
            Long conversationId,
            int sequenceNumber,
            ConversationDirection direction,
            String senderType,
            String redactedContent
    ) {
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.conversationId = Objects.requireNonNull(conversationId, "conversationId");
        this.sequenceNumber = sequenceNumber;
        this.direction = Objects.requireNonNull(direction, "direction");
        this.senderType = Objects.requireNonNull(senderType, "senderType");
        this.redactedContent = Objects.requireNonNull(redactedContent, "redactedContent");
        this.deliveryStatus = direction == ConversationDirection.INBOUND
                ? ConversationMessageStatus.RECEIVED : ConversationMessageStatus.QUEUED;
        this.occurredAt = Instant.now();
    }

    @PrePersist
    void prePersist() {
        this.occurredAt = this.occurredAt == null ? Instant.now() : this.occurredAt;
    }

    public void markSent() {
        this.deliveryStatus = ConversationMessageStatus.SENT;
    }

    public void markFailed() {
        this.deliveryStatus = ConversationMessageStatus.FAILED;
    }

    public Long getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public int getSequenceNumber() {
        return sequenceNumber;
    }

    public ConversationDirection getDirection() {
        return direction;
    }

    public String getSenderType() {
        return senderType;
    }

    public String getRedactedContent() {
        return redactedContent;
    }

    public ConversationMessageStatus getDeliveryStatus() {
        return deliveryStatus;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
