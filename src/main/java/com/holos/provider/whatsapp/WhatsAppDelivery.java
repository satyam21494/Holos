package com.holos.provider.whatsapp;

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
@Table(name = "whatsapp_delivery")
public class WhatsAppDelivery {
    @Id @Column(length = 80) private String deliveryId;
    @Column(nullable = false, length = 80) private String tenantId;
    @Column(length = 80) private String templateId;
    @Column(nullable = false, length = 40) private String toPhoneNumber;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private WhatsAppMessageType messageType;
    @Column(length = 40) private String provider;
    @Column(length = 180) private String providerMessageId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private WhatsAppDeliveryStatus status;
    @Column(nullable = false, length = 128) private String contentHash;
    @Column(length = 80) private String errorCode;
    @Column(length = 500) private String errorMessage;
    @Column(nullable = false) private Instant createdAt;
    @Column(nullable = false) private Instant updatedAt;
    private Instant deliveredAt;

    protected WhatsAppDelivery() { }
    public WhatsAppDelivery(String tenantId, String templateId, String toPhoneNumber, WhatsAppMessageType messageType, String contentHash) {
        this.deliveryId = "whdel_" + UUID.randomUUID(); this.tenantId = tenantId; this.templateId = templateId;
        this.toPhoneNumber = toPhoneNumber; this.messageType = messageType; this.contentHash = contentHash;
        this.status = WhatsAppDeliveryStatus.QUEUED; this.createdAt = Instant.now(); this.updatedAt = createdAt;
    }
    public void accepted(String provider, String providerMessageId, WhatsAppDeliveryStatus status) {
        this.provider = provider; this.providerMessageId = providerMessageId;
        this.status = status == null ? WhatsAppDeliveryStatus.ACCEPTED : status;
    }
    public void failed(String code, String message) { status = WhatsAppDeliveryStatus.FAILED; errorCode = code; errorMessage = message == null ? "Provider rejected the message" : message.substring(0, Math.min(500, message.length())); }
    /** Guards against a replayed/out-of-order delivery webhook regressing a terminal DELIVERED
     * status back to an earlier one — the same discipline {@code SmsDelivery.receipt} already
     * applies; see the M5 finding in docs/post-pr60-production-readiness-review.md. */
    public void receipt(WhatsAppDeliveryStatus status, String errorCode, String errorMessage) {
        if (this.status == WhatsAppDeliveryStatus.DELIVERED && status != WhatsAppDeliveryStatus.DELIVERED) return;
        this.status = status; this.errorCode = errorCode; this.errorMessage = errorMessage;
        if (status == WhatsAppDeliveryStatus.DELIVERED) deliveredAt = Instant.now();
    }
    @PreUpdate void preUpdate() { updatedAt = Instant.now(); }
    public String getDeliveryId() { return deliveryId; } public String getTenantId() { return tenantId; }
    public String getTemplateId() { return templateId; } public String getToPhoneNumber() { return toPhoneNumber; }
    public WhatsAppMessageType getMessageType() { return messageType; } public String getProvider() { return provider; }
    public String getProviderMessageId() { return providerMessageId; } public WhatsAppDeliveryStatus getStatus() { return status; }
    public String getContentHash() { return contentHash; } public String getErrorCode() { return errorCode; }
    public String getErrorMessage() { return errorMessage; } public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; } public Instant getDeliveredAt() { return deliveredAt; }
}
