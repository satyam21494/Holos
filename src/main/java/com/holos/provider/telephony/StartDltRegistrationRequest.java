package com.holos.provider.telephony;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record StartDltRegistrationRequest(
        @NotNull DltPlatform dltPlatform,
        @NotBlank String companyName,
        @NotBlank String gstNumber,
        @NotBlank String panNumber,
        @NotBlank String authorizedSignatoryName
) {
}
