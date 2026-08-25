package com.holos.telephony.routing;

import jakarta.validation.constraints.NotNull;

public record ApplyCallerIdentityStatusRequest(
        @NotNull CallerIdentityRegistrationStatus registrationStatus,
        @NotNull StirShakenStatus stirStatus,
        String attestation,
        @NotNull CnamStatus cnamStatus,
        String providerReference
) {
}
