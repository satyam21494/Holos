package com.holos.provider.telephony;

import jakarta.validation.constraints.NotBlank;

public record ConfirmTemplateApprovedRequest(@NotBlank String dltTemplateId) {
}
