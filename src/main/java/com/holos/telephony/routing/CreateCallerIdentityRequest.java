package com.holos.telephony.routing;

import com.holos.provider.telephony.TelephonyCredentialProvider;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateCallerIdentityRequest(
        @NotNull TelephonyCredentialProvider provider,
        @NotBlank String phoneNumber,
        @NotBlank String countryIso,
        String displayName,
        String brandName
) {
}
