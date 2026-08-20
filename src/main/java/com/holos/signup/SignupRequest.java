package com.holos.signup;

import com.holos.industry.IndustryType;
import com.holos.tenant.ExpectedCallVolume;
import com.holos.tenant.TenantPersona;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * {@code persona} and {@code expectedMonthlyCallVolume} are both optional, unlike every other
 * field here — the segmentation question a real signup form asks to route plan/sales-assist, not a
 * gate on creating the tenant. A signup that skips them behaves exactly as it did before these
 * fields existed.
 */
public record SignupRequest(
        @NotBlank
        @Pattern(regexp = "[a-z0-9][a-z0-9-]{1,78}[a-z0-9]", message = "tenantId must use lowercase letters, numbers, and hyphens")
        String tenantId,

        @NotBlank
        @Size(max = 160)
        String displayName,

        @NotNull
        IndustryType industry,

        @NotBlank
        @Email
        @Size(max = 254)
        String ownerEmail,

        TenantPersona persona,

        ExpectedCallVolume expectedMonthlyCallVolume
) {
}
