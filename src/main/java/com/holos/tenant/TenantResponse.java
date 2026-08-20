package com.holos.tenant;

import com.holos.industry.IndustryType;
import java.time.Instant;

public record TenantResponse(
        String tenantId,
        String displayName,
        IndustryType industry,
        TenantStatus status,
        String timezone,
        String defaultLanguage,
        String ownerEmail,
        TenantPersona persona,
        ExpectedCallVolume expectedMonthlyCallVolume,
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
                tenant.getPersona(),
                tenant.getExpectedMonthlyCallVolume(),
                tenant.getCreatedAt()
        );
    }
}
