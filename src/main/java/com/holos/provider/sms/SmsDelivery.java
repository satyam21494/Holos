package com.holos.provider.sms;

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
@Table(name = "sms_delivery")
public class SmsDelivery {
    @Id @Column(length = 80) private String deliveryId;
    @Column(nullable = false, length = 80) private String tenantId;
    @Column(nullable = false, length = 40) private String toPhoneNumber;
    @Column(nullable = false, length = 128) private String bodyHash;
    @Column(length = 40) private String provider;
    @Column(length = 180) private String providerMessageId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private SmsDeliveryStatus status;
    @Column(length = 40) private String messageType;
    @Column(length = 120) private String campaignId;
    @Column(length = 80) private String errorCode;
    @Column(length = 500) private String errorMessage;
    @Column(nullable = false) private Instant createdAt;
    @Column(nullable = false) private Instant updatedAt;
    private Instant deliveredAt;
    protected SmsDelivery() { }
    public SmsDelivery(String tenantId, String toPhoneNumber, String bodyHash, String provider, String messageType, String campaignId) {
        this.deliveryId = "sms_" + UUID.randomUUID(); this.tenantId = tenantId; this.toPhoneNumber = toPhoneNumber; this.bodyHash = bodyHash;
        this.provider = provider; this.messageType = messageType; this.campaignId = campaignId; this.status = SmsDeliveryStatus.QUEUED;
        this.createdAt = Instant.now(); this.updatedAt = createdAt;
    }
    public void accepted(String providerMessageId, SmsDeliveryStatus providerStatus) { this.providerMessageId = providerMessageId; this.status = providerStatus == null ? SmsDeliveryStatus.ACCEPTED : providerStatus; }
    public void blocked(String reason) { status = SmsDeliveryStatus.BLOCKED; errorMessage = reason; }
    public void failed(String errorCode, String errorMessage) { status = SmsDeliveryStatus.FAILED; this.errorCode = errorCode; this.errorMessage = errorMessage == null ? "Provider rejected the message" : errorMessage.substring(0, Math.min(500, errorMessage.length())); }
    public void receipt(SmsDeliveryStatus status, String errorCode, String errorMessage) {
        if (this.status == SmsDeliveryStatus.DELIVERED && status != SmsDeliveryStatus.DELIVERED) return;
        this.status = status; this.errorCode = errorCode; this.errorMessage = errorMessage;
        if (status == SmsDeliveryStatus.DELIVERED) deliveredAt = Instant.now();
    }
    @PreUpdate void preUpdate() { updatedAt = Instant.now(); }
    public String getDeliveryId() { return deliveryId; } public String getTenantId() { return tenantId; }
    public String getToPhoneNumber() { return toPhoneNumber; } public String getBodyHash() { return bodyHash; }
    public String getProvider() { return provider; } public String getProviderMessageId() { return providerMessageId; }
    public SmsDeliveryStatus getStatus() { return status; } public String getMessageType() { return messageType; }
    public String getCampaignId() { return campaignId; } public String getErrorCode() { return errorCode; }
    public String getErrorMessage() { return errorMessage; } public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; } public Instant getDeliveredAt() { return deliveredAt; }
}
