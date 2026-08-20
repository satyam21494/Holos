package com.holos.tenant;

import com.holos.industry.IndustryType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TenantOnboardingRequest(
        @NotBlank
        @Pattern(regexp = "[a-z0-9][a-z0-9-]{1,78}[a-z0-9]", message = "tenantId must use lowercase letters, numbers, and hyphens")
        String tenantId,

        @NotBlank
        @Size(max = 160)
        String displayName,

        @NotNull
        IndustryType industry,

        @Size(max = 80)
        String timezone,

        @Size(max = 20)
        String defaultLanguage,

        @Email
        @Size(max = 254)
        String ownerEmail,

        TenantPersona persona,

        ExpectedCallVolume expectedMonthlyCallVolume
) {
}
