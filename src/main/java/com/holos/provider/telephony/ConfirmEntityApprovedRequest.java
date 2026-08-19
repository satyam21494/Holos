package com.holos.provider.telephony;

import jakarta.validation.constraints.NotBlank;

public record ConfirmEntityApprovedRequest(@NotBlank String principalEntityId) {
}
