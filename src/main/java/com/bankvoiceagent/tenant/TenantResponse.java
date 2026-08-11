package com.bankvoiceagent.tenant;

import com.bankvoiceagent.industry.IndustryType;
import java.time.Instant;

public record TenantResponse(
        String tenantId,
        String displayName,
        IndustryType industry,
        TenantStatus status,
        String timezone,
        String defaultLanguage,
        String ownerEmail,
        Instant createdAt
) {

    public static TenantResponse from(TenantRecord tenant) {
        return new TenantResponse(
                tenant.getTenantId(),
                tenant.getDisplayName(),
                tenant.getIndustry(),
                tenant.getStatus(),
                tenant.getTimezone(),
                tenant.getDefaultLanguage(),
                tenant.getOwnerEmail(),
                tenant.getCreatedAt()
        );
    }
}
