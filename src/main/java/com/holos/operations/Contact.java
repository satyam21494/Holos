package com.holos.operations;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "contact")
public class Contact {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id; @Column(nullable = false, unique = true) private String contactId; @Column(nullable = false) private String tenantId; private String externalReference; private String fullName; @Column(nullable = false) private String phoneNumber; private String email; @Enumerated(EnumType.STRING) @Column(nullable = false) private ContactConsentStatus consentStatus; private String consentSource; private Instant consentedAt; @Enumerated(EnumType.STRING) @Column(nullable = false) private DncStatus dncStatus; @Column(nullable = false, columnDefinition = "TEXT") private String tagsJson; @Column(nullable = false, columnDefinition = "TEXT") private String attributesJson; @Column(nullable = false) private Instant createdAt; @Column(nullable = false) private Instant updatedAt;
    protected Contact() {}
    public Contact(String tenantId, String externalReference, String fullName, String phoneNumber, String email, String tagsJson, String attributesJson) { this.contactId = "con_" + UUID.randomUUID(); this.tenantId = tenantId; this.externalReference = externalReference; this.fullName = fullName; this.phoneNumber = phoneNumber; this.email = email; this.consentStatus = ContactConsentStatus.UNKNOWN; this.dncStatus = DncStatus.CLEAR; this.tagsJson = tagsJson; this.attributesJson = attributesJson; this.createdAt = Instant.now(); this.updatedAt = this.createdAt; }
    public void updateConsent(ContactConsentStatus status, String source) { consentStatus = status; consentSource = source; consentedAt = status == ContactConsentStatus.CONSENTED ? Instant.now() : null; updatedAt = Instant.now(); }
    public void updateDnc(DncStatus status) { dncStatus = status; updatedAt = Instant.now(); }
    public Long getId() { return id; } public String getContactId() { return contactId; } public String getTenantId() { return tenantId; } public String getExternalReference() { return externalReference; } public String getFullName() { return fullName; } public String getPhoneNumber() { return phoneNumber; } public String getEmail() { return email; } public ContactConsentStatus getConsentStatus() { return consentStatus; } public String getConsentSource() { return consentSource; } public Instant getConsentedAt() { return consentedAt; } public DncStatus getDncStatus() { return dncStatus; } public String getTagsJson() { return tagsJson; } public String getAttributesJson() { return attributesJson; } public Instant getCreatedAt() { return createdAt; } public Instant getUpdatedAt() { return updatedAt; }
}
