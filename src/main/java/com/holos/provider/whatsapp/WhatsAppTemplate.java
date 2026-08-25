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
@Table(name = "whatsapp_template")
public class WhatsAppTemplate {
    @Id @Column(length = 80) private String templateId;
    @Column(nullable = false, length = 80) private String tenantId;
    @Column(nullable = false, length = 120) private String name;
    @Column(nullable = false, length = 20) private String language;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private WhatsAppTemplateCategory category;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private WhatsAppTemplateStatus status;
    @Column(length = 500) private String headerText;
    @Column(nullable = false, length = 4000) private String bodyText;
    @Column(length = 500) private String footerText;
    @Column(length = 1000) private String mediaUrl;
    @Column(nullable = false, columnDefinition = "TEXT") private String buttonsJson;
    @Column(nullable = false, columnDefinition = "TEXT") private String listSectionsJson;
    @Column(length = 180) private String providerTemplateId;
    @Column(nullable = false) private Instant createdAt;
    @Column(nullable = false) private Instant updatedAt;

    protected WhatsAppTemplate() { }

    public WhatsAppTemplate(
            String tenantId, String name, String language, WhatsAppTemplateCategory category,
            String headerText, String bodyText, String footerText, String mediaUrl,
            String buttonsJson, String listSectionsJson, String providerTemplateId
    ) {
        this.templateId = "whtpl_" + UUID.randomUUID();
        this.tenantId = tenantId;
        this.name = name;
        this.language = language;
        this.category = category;
        this.status = WhatsAppTemplateStatus.DRAFT;
        this.headerText = headerText;
        this.bodyText = bodyText;
        this.footerText = footerText;
        this.mediaUrl = mediaUrl;
        this.buttonsJson = buttonsJson;
        this.listSectionsJson = listSectionsJson;
        this.providerTemplateId = providerTemplateId;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void update(
            String name, String language, WhatsAppTemplateCategory category, String headerText,
            String bodyText, String footerText, String mediaUrl, String buttonsJson,
            String listSectionsJson, String providerTemplateId
    ) {
        this.name = name; this.language = language; this.category = category; this.headerText = headerText;
        this.bodyText = bodyText; this.footerText = footerText; this.mediaUrl = mediaUrl;
        this.buttonsJson = buttonsJson; this.listSectionsJson = listSectionsJson; this.providerTemplateId = providerTemplateId;
        if (status == WhatsAppTemplateStatus.APPROVED) status = WhatsAppTemplateStatus.DRAFT;
        this.updatedAt = Instant.now();
    }

    public void approve(String providerTemplateId) {
        if (providerTemplateId != null && !providerTemplateId.isBlank()) this.providerTemplateId = providerTemplateId.trim();
        status = WhatsAppTemplateStatus.APPROVED;
        updatedAt = Instant.now();
    }

    public void pause() { status = WhatsAppTemplateStatus.PAUSED; updatedAt = Instant.now(); }
    @PreUpdate void preUpdate() { updatedAt = Instant.now(); }
    public String getTemplateId() { return templateId; }
    public String getTenantId() { return tenantId; }
    public String getName() { return name; }
    public String getLanguage() { return language; }
    public WhatsAppTemplateCategory getCategory() { return category; }
    public WhatsAppTemplateStatus getStatus() { return status; }
    public String getHeaderText() { return headerText; }
    public String getBodyText() { return bodyText; }
    public String getFooterText() { return footerText; }
    public String getMediaUrl() { return mediaUrl; }
    public String getButtonsJson() { return buttonsJson; }
    public String getListSectionsJson() { return listSectionsJson; }
    public String getProviderTemplateId() { return providerTemplateId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
